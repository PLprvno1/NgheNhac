# Kết quả kiểm thử TASK 04B

Ngày 28/11/2026, giờ Việt Nam. Windows 11, Android Emulator Pixel_4 x86_64 API 37 với AVD thử nghiệm mới, Media3 1.11.1, Gradle 9.5.0, JDK 17. Source ở `F:\NgheNhac`. Dùng APK debug và APK instrumentation trên emulator. Không đóng gói APK/AAB release.

## Nội dung thử

- Hai bản toàn bài của **Anchors Aweigh** qua Commons HTTPS, bản United States Navy Band khoảng 40 giây và US Naval Academy Band khoảng 171 giây. Commons ghi public domain cho phần trình diễn của cơ quan liên bang Hoa Kỳ và mô tả trạng thái của tác phẩm. Đây là hai bản riêng biệt và có credit. [Bản Navy Band](https://commons.wikimedia.org/wiki/File:United_States_Navy_(Anchors_Aweigh).mp3) · [Bản USNA](https://commons.wikimedia.org/wiki/File:%22Anchors_Aweigh%22_by_the_US_Naval_Academy_Band.mp3)
- Hai MP3 do script debug tự sinh từ tín hiệu sine 330/440 Hz, dài 36/150 giây. Python phục vụ HTTP range qua loopback emulator, có tốc độ giới hạn để quan sát buffering và có thể cắt kết nối. Một tệp MP3 sine độc lập trong MediaStore dùng để kiểm thử local. Log và ZIP chỉ giữ bằng chứng kiểm thử.

## Build và hồi quy

| Hạng mục | Trạng thái | Bằng chứng |
|---|---|---|
| Build debug và instrumentation APK, 3 unit test | PASS | `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest`. `lintDebug` có 0 lỗi, 12 cảnh báo. |
| Native local và Queue Editor | PASS | Instrumentation `Task04QueueTest` và `ExampleInstrumentedTest` đạt. Gồm local play, sửa queue, Shuffle, Repeat và chuyển bài. |
| Cấu hình biến thể release và dữ liệu | PASS | Manifest debug khai báo PoC và cấu hình loopback. Manifest release không có hai khai báo này. `compileReleaseJavaWithJavac` đạt. Room schema 1 và applicationId giữ theo source. |
| Snapshot cục bộ | PASS | Snapshot v1 giữ nguyên mục, UUID, thứ tự, mode và vị trí 3.310 ms khi PoC phát. Force Stop rồi mở lại khôi phục bài local ở trạng thái Pause. |
| Room schema và lịch sử | PASS | DB emulator có `user_version=1`, có lịch sử local và không có URL fixture trong `listening_history`. |
| Theme sáng/tối | PASS | Đổi theme hệ thống sang tối khi loopback phát. Full Player đổi giao diện và MediaSession vẫn PLAYING. |
| IFrame foreground và loại trừ phát đồng thời | PASS | Instrumentation tạm mở lại một video từ TASK 04 theo lối IFrame của app. Native đang phát thì pause khi vào IFrame và lệnh toggle native bị chặn. IFrame ghi `ready`, `playing`, rồi `foreground left; unload`. |
| YouTube Data API live trên AVD thử | BLOCKED | Một lượt `videos.list` từ Home trả HTTP 403 `ACCESS_DENIED`. Phép kiểm tra IFrame dùng ID đã biết và không gọi Data API. |

## Audio streaming

| Hạng mục | Trạng thái | Bằng chứng |
|---|---|---|
| HTTPS progressive, audio-only, phát trước khi có toàn bộ tệp | PASS | Log từ Player ghi `audio=true video=false seekable=true bufferedMs=59112 durationMs=170966` khi vừa bắt đầu phát bản USNA. Cả hai URL trả HTTP 206 với byte range 0–1023. |
| Commons search, metadata, chọn bài và phát full track | PASS | Tìm Anchors Aweigh trả hai bản đã duyệt. Chọn USNA mở Full Player, tiến độ tăng từ 00:02 lên 00:10. Native cũng phát bản Navy Band 40 giây. Chỉ xác nhận 2 fixture. |
| Mở trực tiếp HTTPS trong PoC A | PASS sau khi chờ giới hạn | Nút phát trực tiếp trên bản debug cuối đưa MediaSession sang `PLAYING` với bản MP3 Navy Band. |
| CDN trả giới hạn | BLOCKED trong lượt gọi bị giới hạn | CDN trả HTTP 429 kèm `Retry-After: 600`, app hiển thị lỗi nguồn. Tạm dừng request đến hết thời gian chờ và dùng loopback cho phép thử điều khiển. |
| Pause, resume, seek, Previous/Next và tự chuyển bài | PASS | Loopback giữ nguyên vị trí khi pause, resume chạy tiếp. Next qua bản 150 giây và Previous quay về bản đầu. Tua tới 33.917 giây của bản 36 giây và tự chuyển bài. |
| Mini Player và Full Player | PASS | Native UI hiển thị metadata, tiến độ và artwork mặc định qua cùng controller. |
| Background, screen-off, Notification và MediaSession controls | PASS | Sau khi bấm Home rồi tắt màn hình, session tiếp tục PLAYING, tiến độ từ 1.133 lên 7.115 giây trong mẫu đo. Notification có nội dung audio và nút Pause. Lệnh Pause/Play từ hệ thống đổi trạng thái đúng. |
| Audio Focus | PASS cho yêu cầu focus | Android Audio Focus stack ghi NgheNhac giữ `GAIN`, usage `USAGE_MEDIA`. Tình huống có cuộc gọi, focus ducking và tai nghe vật lý là NOT_TESTED. |
| Mất nguồn và thử lại | PASS | Gỡ đường adb reverse rồi mở queue mới, Media3 báo `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED` và Full Player hiển thị lỗi. Gắn lại route rồi nhấn Phát một lần, session trở lại PLAYING. |
| AAC/M4A, Opus/WebM, HLS, DASH mới | NOT_TESTED | PoC tập trung MP3. HLS/DASH cần module riêng theo định dạng nguồn. |
| Kho phổ biến Việt Nam/quốc tế | NOT_TESTED cho playback | So sánh metadata Audius và bằng chứng tìm video đã có, chưa xác minh danh mục audio mainstream hợp lệ trong app. |

## Cách lặp lại

1. Mở **Streaming PoC** từ launcher của bản debug. Chọn **Phát hai bản MP3 qua HTTPS** cho PoC A. Chọn **Tìm trên Wikimedia Commons** với từ khóa mặc định, rồi chọn một kết quả cho PoC B.
2. Để thử luồng điều khiển tách khỏi CDN, chạy `python app/src/debug/tools/serve_audio_fixtures.py` trên máy có FFmpeg, sau đó `adb reverse tcp:8765 tcp:8765` và chọn **Phát audio tự tạo từ máy thử nghiệm**. Dùng Full Player, Mini Player và media controls. Để mô phỏng mất nguồn, gỡ reverse, mở một queue audio thử mới, rồi gắn lại reverse để thử Play lần nữa.

Ảnh emulator gồm [tìm Commons](screenshots/01-commons-search.png), [Full Player HTTPS](screenshots/02-full-player.png), [Mini Player](screenshots/03-mini-player.png), [Notification](screenshots/04-media-notification.png), [lỗi kết nối](screenshots/05-offline-error.png) và [theme tối](screenshots/06-full-player-dark.png). Log đã lọc nằm trong [playback-smoke.log](logs/playback-smoke.log) và [catalog-sample.log](logs/catalog-sample.log). Phạm vi bằng chứng là các nguồn và môi trường thử đã nêu.
