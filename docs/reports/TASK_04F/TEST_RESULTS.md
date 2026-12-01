# Kiểm thử TASK 04F

Ngày 28/11/2026, Pixel_4 API 37, bản debug Java/XML, JDK 17, Gradle 9.5.0. Smoke test dùng URL nhạc công khai và fixture local đã có trên emulator để kiểm tra chuyển nguồn.

| Kiểm tra | Kết quả | Quan sát |
| --- | --- | --- |
| `assembleDebug`, `testDebugUnitTest`, `lintDebug` | PASS | 7 unit test, 0 lỗi lint và 13 cảnh báo. Một cảnh báo chỉ ra việc bật JavaScript cho Widget |
| Cài và mở debug Activity | PASS | Cài cập nhật bằng ADB, giữ dữ liệu ứng dụng |
| oEmbed bài, playlist, profile, artwork | PASS | HTTP 200 trên PC. Android tải thành công các mẫu bài/playlist |
| Tải và phát âm thanh thực | PASS | READY, PLAY, PLAY_PROGRESS tăng. AAudio media started, 48 kHz, không mute khi phát Happier |
| Pause/Resume và Seek | PASS | Pause gần 4,14 s, seek giữa bài của Đen đến 100.345 ms, phát tiếp. Tua gần cuối và FINISH xác nhận các mẫu full |
| Preview | PASS | Bản live của HIEUTHUHAI phát tự nhiên đến 29.753 ms rồi FINISH. Metadata công bố 327.027 ms. UI hiện chỉ báo đoạn ngắn |
| Playlist | PASS | `getSounds` trả sáu mục gồm năm tiêu đề. Index 0 → 1 → 0 → 2. Index 2 FINISH ở khoảng 447.105 ms, sau đó PLAY index 3 |
| Lỗi URL/404 | PASS | Từ chối host ngoài SoundCloud. URL công khai không tồn tại hiển thị lỗi và nút thử lại |
| Track được uploader xác nhận chủ động tắt nhúng | NOT_TESTED | Chưa có mẫu xác minh độc lập |
| Mất mạng rồi khôi phục | PASS | Ngắt Wi-Fi/dữ liệu trên phép thử, nhận lỗi oEmbed, khôi phục và bấm Thử lại đến READY |
| Android Home, tắt màn hình | PASS | Cả hai đều tháo Widget. Quay lại Home mở lại Widget ở READY và chờ người dùng bấm phát |
| Light/Dark | PASS | Kiểm tra giao diện Android và Widget hiển thị khi đổi theme. Khôi phục thiết lập ban đầu |
| Mẫu tuyển chọn và Intent tìm kiếm | PASS | Chọn bài của Đen qua hộp mẫu. Nút tìm kiếm mở trình xử lý URL của hệ thống |
| Local → SoundCloud → YouTube → SoundCloud → Local | PASS | Local tạm dừng khi Widget nhận phiên phát và giữ cùng media ID. Lệnh phát native bị chặn khi Widget mở. Khi mở YouTube, WebView SoundCloud bị tháo. Quay lại SoundCloud ở READY. Trở về Thư viện và phát lại local bằng thao tác chủ động |
| YouTube đang phát → SoundCloud → YouTube | PASS | Smoke test tái sử dụng video IFrame, xác nhận phát rồi mở SoundCloud. Widget chạy khi YouTube rời foreground. Quay lại YouTube ở READY |
| Background thực, Mini Player và notification SoundCloud | NOT_TESTED | Widget foreground là phạm vi của PoC |
| REST và phát SoundCloud trong Media3 | BLOCKED | Chưa có thông tin xác thực REST hợp lệ |

## Widget JavaScript

`SC.Widget`, `toggle`, `seekTo`, `next`, `prev`, `skip`, `getDuration`, `getPosition`, `getCurrentSound`, `getCurrentSoundIndex`, `getSounds`, `isPaused` được nối vào PoC. Getter dùng callback. READY, PLAY, PAUSE, FINISH, SEEK và PLAY_PROGRESS xuất hiện trên Emulator. Xem [tài liệu phương thức và sự kiện](https://developers.soundcloud.com/docs/api/html5-widget).

- **PASS** với các lệnh bổ sung gọi qua API của Widget đang hiển thị. `setVolume` cho giá trị đọc lại 67 rồi được đặt lại 100. `play` và `pause` chuyển `isPaused` thành false/true. `getPosition` trả 1.968 ms sau khi pause. `load` trả callback với metadata Lạ Lùng. UI Android tiếp tục dùng Widget mới khi người dùng đổi URL.
- **PASS** với ERROR. Khi gọi `load` cho URL không tồn tại trong phép thử JavaScript, Widget đi vào trạng thái lỗi của Android.
- **FAIL** quan sát LOAD_PROGRESS trong smoke test. Listener đã đăng ký nhưng sự kiện không xuất hiện trong log. UI dùng READY, PLAY_PROGRESS và timeout cho trạng thái tải và vị trí.

## Ảnh thật từ Pixel_4

1. [Màn SoundCloud debug](screenshots/01-soundcloud-debug.png)
2. [Bài Việt Nam đang phát](screenshots/02-vietnam.png)
3. [Điều khiển tua, đã tạm dừng ở 1:40](screenshots/03-seek-paused.png)
4. [Bài quốc tế đang phát](screenshots/04-international-playing.png)
5. [Playlist và điều khiển chuyển bài](screenshots/05-playlist-playing.png)
6. [Hộp chọn bài trong playlist](screenshots/06-playlist-picker.png)
7. [URL không khả dụng và nút thử lại](screenshots/07-unavailable.png)
8. [Dark Theme với Widget](screenshots/08-dark-mode.png)
