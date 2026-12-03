# TASK 21A – Kết quả kiểm thử

**Môi trường:** AVD `Pixel_4` (`emulator-5554`), JDK 17, mạng thật (Tavily, SoundCloud).

## 1. Build, unit, lint

| Profile | Build | Unit | Lint |
|---|---|---|---|
| Demo | PASS | 97/97 (92 cũ và 5 `DailyDiscoveryTest`) | 0 lỗi / 11 cảnh báo (bằng baseline) |
| Standard (`-PdemoDownloads=false`) | PASS | 97/97 | 0 lỗi / 6 cảnh báo (bằng baseline) |

Instrumentation: không chạy. Không có test instrumentation nào liên quan đến Home hay Discovery, và luồng phát đã được kiểm E2E trên thiết bị. Không còn test APK trên máy.

## 2. E2E trên Pixel_4 (Demo, phiên Khách)

| # | Luồng | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Home của Khách hiện "Khám phá hôm nay": 12 bài, 3 chủ đề (Chill, Tập luyện, K-pop), có ảnh, tên và nghệ sĩ | PASS | ảnh 01, 03 |
| 1a | Lần chạy đầu chỉ có 5 bài vì Tavily trả nhiều set. Đã sửa bằng cách đọc thêm các trang đã cache và thêm chủ đề dự phòng; sau đó đủ 12 bài | PASS sau khi sửa | — |
| 2 | Chạm bài thứ 6 → `media_session` queue có 12 mục, `active item id=5`. Snapshot queue trùng thứ tự danh sách | PASS | ảnh 02 |
| 2a | Lần chạm đầu **crash** (NPE `historyTrack`, lỗi có sẵn). Đã sửa | PASS sau khi sửa | — |
| 3 | Tua tới 97%, tắt màn hình → tự chuyển id 5 → 6, vẫn `PLAYING`, vị trí tăng đều | PASS | `logs/e2e-autoadvance.txt` |
| 3a | Repeat lặp một bài (cài đặt cũ của Khách): bài phát lại từ đầu, đúng hành vi | PASS | như trên |
| 3b | Phím media Previous/Next khi tắt màn hình; có notification media | PASS | như trên |
| 3c | Bài cuối queue và Repeat tắt → `STOPPED`, không nạp thêm bài | PASS | như trên |
| 4 | "Phát ngẫu nhiên": 12 mục, `shuffle=true`, Next theo thứ tự đã xáo (8 → 4 → 1) | PASS | `logs/e2e-shuffle.txt` |
| 4a | Repeat lặp tất cả + 11 lần Next liên tục: một lần dừng `ERROR` (HTTP 403); bấm Play phát tiếp. Bài preview được bỏ qua | PARTIAL | như trên |
| 4b | Offline (tắt Wi‑Fi và dữ liệu), cache còn hạn → danh sách hiện ngay, 0 crash | PASS | `logs/e2e-offline-cache.txt` |
| 4c | Offline, cache cũ (lùi 1 ngày) → tải lại thất bại → hiện cache cũ kèm "Không cập nhật được…", ghi nhận `failedAt` | PASS | như trên, ảnh 04 |
| 4d | "Làm mới" lần 1 → đổi vòng chủ đề (Acoustic, Nhạc buồn…). Lần 2 ngay sau đó → "Bạn vừa làm mới…" | PASS | `logs/e2e-refresh.txt` |
| 5 | DB, WAL và prefs của tài khoản Firebase (scope `__u_<uid>`) trùng từng byte với backup sau khi test | PASS | `logs/account-isolation.txt` |
| S | Standard: chạm bài khám phá → mở Widget SoundCloud, không phát nền giả, 0 crash | PASS | `logs/smoke-standard.txt`, ảnh 05 |

## 3. Bảo toàn dữ liệu

Phiên Khách được tạo tạm bằng cách ghi `account_session.xml` = guest, không đăng xuất Firebase. Sau khi test:
- khôi phục 27 file prefs và 7 file DB từ backup, kiểm bằng `cmp` (`bad=0`);
- xoá `home_discovery.xml` để trở về baseline;
- danh sách `files/` không đổi (`logs/restore-final.txt`);
- Wi‑Fi và dữ liệu di động đã bật lại.
