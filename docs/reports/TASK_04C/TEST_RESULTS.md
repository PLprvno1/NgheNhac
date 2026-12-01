# Kết quả kiểm thử TASK 04C

Ngày 28/11/2026, giờ Việt Nam. Windows, Pixel_4 API 37 x86_64, Media3 1.11.1, Gradle 9.5.0, AGP 9.3.3 và JDK 17. Dùng AVD thử nghiệm `emulator-5554`. Chi phí phát sinh 0 đồng.

## Nguồn thử và phạm vi

Hai file audio được script sinh từ sine, qua HTTP loopback và byte range. `ffprobe` ghi AAC trong M4A dài 36.000 giây với bitrate track 127.972 bit/s. WebM có Opus dài 150.008 giây, bitrate toàn container khoảng 118.026 bit/s. Descriptor Opus ghi 96 kb/s danh định của cấu hình encoder. Playback kiểm tra qua track được chọn, tiến trình và MediaSession trên emulator.

Lượt tìm **Faded** dùng API chính thức và key cục bộ. Kết quả chỉ dùng để kiểm tra discovery. Phép thử IFrame dùng video đã biết từ TASK 04 qua đường nhúng hiển thị. Các phép thử resolver và giải mã dùng dữ liệu tổng hợp, không lấy âm thanh từ video này.

## Kết quả

| Kiểm thử | Trạng thái | Bằng chứng |
|---|---|---|
| Một lượt tìm thật | PASS | `search.list` HTTP 200, 794 ms. `videos.list` bổ sung metadata HTTP 200, 109 ms. App phân tích 10 kết quả. Chứng thư APK debug khớp SHA-1 người dùng cung cấp. [Log](logs/youtube-data-api.log) |
| Build Gradle debug opt-in với NewPipe v0.27.1 | PASS | Build/D8 và 7 unit test đạt, gồm 2 test mô hình NewPipe offline. |
| Build debug mặc định | PASS | Build debug và instrumentation APK, 5 unit test. Lint 0 lỗi, 12 cảnh báo. Kiểm tra DEX bản debug mặc định xác nhận không đóng gói NewPipe. Compile Java và merge manifest release đạt, không xuất APK/AAB release. |
| Resolver và định dạng | PASS cho fixture | AAC/M4A, Opus/WebM, từ chối ID hoặc URL chưa đăng ký, phân biệt manifest DASH inline trong probe offline. Descriptor không in URI khi ghi log. |
| Live NewPipe trên YouTube | BLOCKED | Không có căn cứ cho phép phương thức truy cập trên video thử. Không gọi resolver live. |
| AAC/M4A và Opus/WebM qua Media3 | PASS | `audio=true video=false`, selected sample MIME lần lượt `audio/mp4a-latm` và `audio/opus`. AAC tăng 159 → 2.813 ms. Opus dài 150.008 ms theo Media3, khớp container. |
| Full Player, Mini Player, Queue và Seek | PASS | Metadata và artwork mặc định hiển thị ở player. Pause giữ 2.813 ms, resume tiếp tục. Queue hai mục, Next sang Opus, Previous về AAC. Tua AAC gần cuối và tự chuyển sang Opus. |
| Background, screen-off, Notification | PASS | Opus vẫn PLAYING khi về Android Home rồi tắt màn hình, vị trí 1.141 → 7.018 ms. MediaSession nhận Pause/Play từ hệ thống. |
| Mất kết nối và retry | PASS | Bỏ reverse, mở nguồn mới và nhận `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED`. Gắn lại reverse rồi nhấn Phát một lần, AAC chơi tiếp. |
| Local MP3, Queue local, Playback Snapshot | PASS | `Task04QueueTest` và `ExampleInstrumentedTest` đạt. Snapshot v1 chứa một bài local tại 3.338 ms giữ nguyên khi AAC phát. Force Stop rồi mở lại khôi phục bài local ở trạng thái Pause. |
| Favorite local và Room | PASS | Tệp MP3 tổng hợp xuất hiện trong Yêu thích. DB emulator có `user_version=1` và không có URL fixture remote trong bảng `local_tracks`. |
| Fallback IFrame và điều phối hai nguồn | PASS | Mở thủ công lối IFrame với video thử đã biết, không gọi thêm Data API. IFrame vào `ready`, `playing` và tháo khi rời foreground. Native pause khi mở IFrame và bỏ qua lệnh toggle trong lúc video hiện. |
| Chuyển theme và tab | PASS | AAC vẫn PLAYING khi Full Player chuyển sang theme tối và khi chuyển tab Thư viện sang Yêu thích. |
| Live 403/429, timeout, URL ký hết hạn | NOT_TESTED | Lỗi luồng thực cần nguồn có quyền và quyền truy cập phù hợp. |
| HLS/DASH phát thật, codec khác | NOT_TESTED | Phạm vi thực nghiệm là hai tệp progressive. |
| Chỉnh sửa queue online | NOT_TESTED | TASK 04C kiểm tra queue fixture, phát kế/trước và tự chuyển. Play Next/Add từ nguồn YouTube chưa tích hợp. |

Ảnh emulator gồm [tìm YouTube](screenshots/01-youtube-search.png), [màn debug](screenshots/02-audio-resolver-entry.png), [Full Player AAC](screenshots/03-full-player-aac.png), [Queue](screenshots/04-queue-aac-opus.png), [Mini Player Opus](screenshots/05-mini-player-opus.png), [Notification](screenshots/06-media-notification.png), [lỗi mạng](screenshots/07-network-error.png) và [IFrame](screenshots/08-youtube-iframe.png). Ảnh audio, queue và notification dùng riêng fixture tổng hợp. [Log playback](logs/playback-smoke.log)
