# Kết quả kiểm thử – TASK 16

Pixel_4 (`emulator-5554`, Android 17). Không có thiết bị thật.

## Build (lượt cuối, mỗi profile một lần sau lần sửa source cuối cùng)

| Profile | assemble | Unit | Lint |
|---|---|---|---|
| Demo | PASS | **92/92** | **0 lỗi / 11 cảnh báo** |
| Standard | PASS | **92/92** | **0 lỗi / 11 cảnh báo** |

## Instrumentation

| Ca | Demo | Standard |
|---|---|---|
| Nhóm chỉ gồm bài thiết bị, SoundCloud yêu thích (fixture) không lọt vào, mỗi bài đúng một nhóm, có facts thư mục | PASS | PASS |
| Yêu thích hàng loạt (1 transaction) và thêm playlist nhiều bài, chống trùng, dữ liệu cũ giữ nguyên | PASS | PASS |
| Lựa chọn sắp xếp và phạm vi lưu qua màn hình | PASS (lặp lại PASS trên APK bàn giao) | – |
| Chi tiết Thư mục: nhấn giữ và chạm chọn 2 bài → Yêu thích +2 → Play All, hàng đợi 5/5 | **FAIL (harness)** → sửa → **PASS** (lặp lại PASS trên APK bàn giao) | PASS |
| Hồi quy Favorites 15B.2 | PASS | – |
| Hồi quy Playlist 15B.3 | PASS | – |

Ca "FAIL (harness)": `findViewHolderForAdapterPosition` trả `null`, vì sau nhấn giữ adapter rebind và còn cập nhật đang chờ. Log chẩn đoán cho thấy danh sách đã layout đủ (`children=5`, `RESUMED`). Test được sửa để lấy tham chiếu các hàng trước khi thao tác. Đây không phải lỗi sản phẩm.

Log: `logs/instrument-demo.txt`, `instrument-demo-rerun-group.txt`, `instrument-demo-final-apk.txt`, `instrument-standard.txt`, `logcat-task16*.txt`. Nhóm thực tế: 5 nghệ sĩ (gồm "Không rõ nghệ sĩ"), 2 album, 1 thư mục `Music/NgheNhac`.

## E2E UI (Demo, live)

| Bước | Kết quả | Ảnh |
|---|---|---|
| Thư viện → Nghệ sĩ: 4 nghệ sĩ và "Không rõ nghệ sĩ" ở cuối | PASS | 01 |
| Thư mục → `Music/NgheNhac`: 5 bài · 18:25, ảnh bìa, Phát tất cả/Ngẫu nhiên/Chọn nhiều bài | PASS | 02 |
| Nhấn giữ rồi chạm: 3 bài được chọn, dấu check, nền nhấn mạnh, thanh thao tác | PASS | 03 |
| Playlist → Tạo playlist "TASK16 E2E": 3 bài đúng thứ tự · 14:03 | PASS | 04 |
| Phát tất cả: MediaSession PLAYING "Hiraeth" (`logs/e2e-playlist-playback.txt`) | PASS | 05 |
| Tìm "nhu mot" (không dấu) ra "Như Một Người Rưng"; sang Trang chủ rồi quay lại vẫn giữ từ khóa và bộ lọc (`logs/e2e-search-persist.txt`) | PASS | – |

## NOT_TESTED
- Thư viện lớn (hàng nghìn bài) và hiệu năng nhóm.
- Thẻ SD hoặc nhiều volume.
- Ngày thêm trên Android < 10 (đường `DATA`, chỉ kiểm bằng unit test).
- Thêm hàng loạt vào Hàng đợi qua UI (logic có, chưa chạy E2E).
- Thiết bị thật.
- Không chạy lại suite legacy, long-run và download matrix (theo phạm vi task).

## Bảo toàn dữ liệu
- So sánh từng dòng với bản sao DB lúc baseline (`logs/room-before.json`, `room-after-final.json`): **0 thiếu / 0 thừa** ở `download_tasks, favorites, listening_events, listening_history, local_tracks, playlists, playlist_tracks, playlist_covers, saved_links`; `integrity ok`, `user_version 3`.
- Fixture E2E (playlist id 25, 1 listening event, `playedAt` của media/182, dòng `local_tracks` media/145) được tính bằng cách diff với baseline (`logs/cleanup-plan.json`) rồi dọn đúng phạm vi đó.
- Prefs: mọi file trùng từng byte bản sao lưu; `library_filters.xml` do test tạo đã bị xóa.
