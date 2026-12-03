# Kết quả kiểm thử TASK 21B

**Môi trường** · Pixel_4 (emulator-5554), JDK 17, Demo có Python resolver, Standard dùng Widget. Chạy `:app:assembleDebug`, `:app:testDebugUnitTest --tests "com.example.nghenhac.ui.home.*"` và `:app:lintDebug`.

| Phạm vi | Kết quả | Chi tiết |
|---|---|---|
| Demo | PASS | Build thành công, 7/7 unit test, lint 0 lỗi và 11 cảnh báo. [Gradle](logs/demo-final.txt) |
| Standard | PASS | Build thành công, 7/7 unit test, lint 0 lỗi và 11 cảnh báo. [Gradle](logs/standard-final.txt) |
| Quy tắc khám phá | PASS | Năm test daily và hai test chủ đề kiểm tra hạn 24 giờ qua nửa đêm, ranh giới hết hạn và ngưỡng tìm bổ sung sau dedup. [Unit và lint](logs/verification.txt) |
| Điều hướng 6/6 | PASS | Sáu ô có tọa độ ba hàng, hai cột. Chạm từng ô mở đúng tiêu đề. [Home](screenshots/01-home.png) · [Điều hướng](logs/offline.txt) |
| Nhạc Việt live | PASS | 18 bài, 18 artwork. Queue giữ đúng thứ tự và bắt đầu ở bài thứ ba. [Danh sách](screenshots/02-viet.png) · [Cache](logs/cache.txt) · [Queue](logs/queue.txt) |
| Chill live | PASS | 11 bài hợp lệ sau hai truy vấn. Nút tim đổi thành “Bỏ khỏi Yêu thích”, menu có “Thêm vào playlist”. Phát ngẫu nhiên bắt đầu ở vị trí 10; Phát tất cả ở vị trí 0 với queue 11 bài. [Danh sách](screenshots/03-chill.png) · [Log](logs/live-chill.txt) |
| Phát nền, tự chuyển | PASS | Khi màn hình tắt, nghe hết “Đêm Bơ Vơ - Hiền Thục” (342.469 ms), tự sang “Từ giọng hát em - Phương Linh”; MediaSession báo PLAYING, chỉ số 2 → 3, queue vẫn 18. Thử live trên bản Demo đầu của task. [MediaSession](logs/background.txt) |
| Mất mạng, cache và lọc Offline | PASS | Tắt cả Wi-Fi lẫn dữ liệu. Hai chủ đề đã mở trả lại đúng số bài, bốn chủ đề mới báo lỗi mạng. Bộ lọc ẩn cả lưới và khám phá hằng ngày, giữ panel cá nhân hóa. [Log](logs/offline.txt) · [Cache](screenshots/04-offline-chill.png) · [Home Offline](screenshots/05-offline-filter.png) |
| Làm mới không có mạng | PASS | Vẫn hiện 11 bài kèm thông báo dùng cache. Bấm lại hiện thời gian chờ 10 phút. [Log](logs/refresh.txt) |
| Standard | PASS | Chạm bài Nhạc Việt mở SoundCloudPlayerActivity; WebView báo “Sẵn sàng”. [Log](logs/widget.txt) · [Ảnh](screenshots/06-widget.png) |
| Dữ liệu và bàn giao | PASS | Cài đè Demo, khớp SHA-256 APK và 37 file prefs/DB hồ sơ chính. Wi-Fi và dữ liệu đã bật lại. [Trước](logs/account.txt) · [Sau](logs/handoff.txt) |
| Quota thật, nội dung live bốn chủ đề còn lại, thao tác ghi playlist, phát từ bản đã tải | NOT_TESTED | Giữ phạm vi kiểm thử ngắn. Menu playlist và luồng chuyển sang MixedQueue đã được kiểm tra. |

**Lỗi trong quá trình kiểm thử.** Lint Demo lần đầu phát hiện paddingHorizontal trong style yêu cầu API 26; đã thay bằng paddingStart/paddingEnd cho minSdk 24. Một lần lint Standard đọc vị trí cũ trong XML đang chỉnh sửa; chạy lại sau khi ổn định source thành công. Script điều khiển có lần đọc UI trước khi cửa sổ sẵn sàng và có lần chờ tên Activity trung gian thay vì Activity Widget cuối; đã xác minh lại cửa sổ thực tế, WebView và trạng thái “Sẵn sàng”. [Lint ban đầu](logs/demo-initial.txt) · [Log Standard trung gian](logs/standard.txt)
