# TASK 21A – SoundCloud Discovery & Continuous Playback: Báo cáo

**Trạng thái: PASS**, có một giới hạn PARTIAL ghi ở §3.
- Home có mục **"Khám phá hôm nay"**, Khách và tài khoản mới dùng được ngay.
- Chọn một bài sẽ tạo queue từ toàn bộ danh sách và phát liên tục khi tắt màn hình.

## 1. Đã làm

| Hạng mục | Nội dung |
|---|---|
| Danh sách khám phá | 12 bài SoundCloud công khai (tối thiểu 8). Mỗi ngày đổi 3 chủ đề trong 12 chủ đề có sẵn (`Topics`). Kết quả được xen kẽ giữa các chủ đề. Loại set/playlist, link không hợp lệ và bài trùng `TrackKey` |
| Nguồn | Dùng lại `SoundCloudSearchClient` (Tavily + oEmbed). Không thêm API hay dependency. Mỗi chủ đề tốn 1 request Tavily, các trang sau lấy từ cache 10 phút của client. Chỉ khi chưa đủ 8 bài mới tìm thêm tối đa 2 chủ đề dự phòng |
| Cách gọi tên | Chú thích ghi "Bài hát SoundCloud theo chủ đề: …". **Không** gọi là Trending hay bảng xếp hạng |
| Cache | Prefs `home_discovery`, dùng chung cho mọi tài khoản và chỉ chứa link, tiêu đề, ảnh công khai. Cache còn hiệu lực khi cùng ngày và chưa quá 24 giờ. Khi offline hoặc hết quota sẽ hiện cache cũ kèm ghi chú |
| Giới hạn tần suất | "Làm mới": cách nhau ít nhất 10 phút, tối đa 4 lần mỗi ngày. Sau một lần tải tự động thất bại, chờ 30 phút mới thử lại |
| Hiệu năng | Tải trên luồng worker của ViewModel, không chặn lúc khởi động. Danh sách hiện trước, tên và ảnh (oEmbed) được bổ sung sau. Prewarm resolver giống màn Tìm kiếm |
| UI (Design System 18A) | Gồm: tiêu đề, chú thích chủ đề, "Làm mới", "Phát tất cả", "Phát ngẫu nhiên", thanh tiến trình, dòng trạng thái và danh sách `TrackAdapter`. Yêu thích và menu ⋮ (thêm vào playlist) dùng `NativeTrackMenu` có sẵn. Mục này ẩn khi chọn bộ lọc "Offline" |
| Phát liên tục | Gọi `PersonalViewModel.playMixed`, tức `MixedQueue` → `NativePlayback` (một ExoPlayer, một MediaSession). Ưu tiên bản local. Queue dừng ở cuối danh sách, không tự nạp thêm bài |
| **Sửa lỗi crash có sẵn** | `AudioPlaybackService.historyTrack`: biểu thức `long : Long` tự unbox `durationMs = null` gây NPE. App **crash** khi phát bài SoundCloud chưa có thời lượng, gặp ngay lần đầu chạm bài khám phá. Đã sửa bằng một dòng (`Long.valueOf`) |

## 2. Kết quả kiểm thử (chi tiết ở `TEST_RESULTS.md`)

| Hạng mục | Kết quả |
|---|---|
| Build + unit + lint, Demo | PASS · 97/97 (thêm 5 test) · 0 lỗi, 11 cảnh báo (bằng baseline) |
| Build + unit + lint, Standard | PASS · 97/97 · 0 lỗi, 6 cảnh báo (bằng baseline) |
| 1. Home của Khách hiện danh sách | PASS (12 bài) |
| 2. Chọn bài thứ 6 → queue đúng thứ tự | PASS (12 mục trùng thứ tự danh sách, bắt đầu ở chỉ số 5) |
| 3. Hết bài tự chuyển khi tắt màn hình | PASS (id 5 → 6, vẫn `PLAYING`) |
| Next/Previous bằng phím media, notification | PASS |
| Cuối queue (Repeat tắt) | PASS (`STOPPED`, không nạp thêm) |
| 4. Shuffle / Repeat một bài / Repeat tắt | PASS |
| 4. Repeat lặp tất cả | PARTIAL (xem §3) |
| 4. Offline: cache còn hạn, cache cũ kèm ghi chú | PASS |
| Giới hạn "Làm mới" | PASS |
| 5. Dữ liệu tài khoản không bị ảnh hưởng | PASS (DB và prefs của tài khoản Firebase trùng từng byte) |
| Smoke Standard | PASS (mở Widget, không phát nền giả, 0 crash) |

## 3. Giới hạn

- **Bấm Next liên tục rất nhanh** (11 lần, mỗi lần cách 1,5 giây) khi bật Repeat lặp tất cả:
  - CDN trả HTTP 403 nhiều lần, và một lần player dừng ở `ERROR` thay vì tự re-prepare.
  - Bấm Play là phát tiếp bình thường; queue không mất.
  - Lỗi nằm trong logic khôi phục stream có sẵn (TASK 15/18B). Task này cấm sửa resolver nên chưa đụng tới.
  - Ở nhịp sử dụng bình thường (tự chuyển bài, vài lần Next) không gặp.
- Bài dạng preview (ví dụ "With a Glass of Wine") vẫn xuất hiện trong danh sách. Khi phát, chính sách cũ tự bỏ qua bài đó.
- Xem thêm `KNOWN_LIMITATIONS.md`.

## 4. Dữ liệu và APK

- Pixel_4 đã được khôi phục về backup trước task:
  - 27 file prefs và 7 file DB trùng từng byte; danh sách `files/` không đổi.
  - Hai file Firebase Auth không bị ghi, và cũng không được sao chép ra ngoài.
- Không wipe, không uninstall app, không clear data, không đăng xuất tài khoản thật. Phiên Khách chỉ được tạo tạm bằng prefs.
- APK (debug):

| Profile | Dung lượng | SHA-256 |
|---|---|---|
| Demo (đã cài lại) | 60.169.034 byte | `67B824BEBCA376AE4D67CEB6C222EAB02A21437D253FC2BE4748CC94CC45736C` |
| Standard | 15.405.030 byte | `8E7506982A161B6266ECEF790A0E30D52798BB9D9D54D1BE89165076396EE684` |

- Không commit, không push. Dừng tại TASK 21A.
