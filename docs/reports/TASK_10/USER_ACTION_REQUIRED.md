# Hướng dẫn bàn giao

Không cần reset app/database, cấu hình lại API key, đăng nhập hoặc gửi cookie/token.

Sync Gradle bằng cấu hình hiện có:
```powershell
.\tools\build-debug.ps1 -Install
.\tools\build-debug.ps1 -Standard -Install
```
Demo APK: app/build-demo/outputs/apk/debug/app-debug.apk.
Standard APK: app/build-standard/outputs/apk/debug/app-debug.apk.
App/test APK phải cùng profile; Standard không chứa Python và direct flags tắt. Cuối task cài lại Demo.

Dùng Play Now/collection để chủ động chuyển về local; mở YouTube/SoundCloud sẽ pause native và giữ queue. Rời online không tự resume local. File direct đã tải hợp lệ được ưu tiên từ entry UI, có thể mở YouTubePlayerActivity thuần khi cần xem video. Mini native ẩn khi online giữ quyền, không có điều khiển background online giả.

Phiên native baseline được phục hồi sau test; mở app ở pause, nhấn play khi muốn tiếp tục. Xem TEST_RESULTS và matrix PB01–PB35 cho phạm vi thật.

Cần kiểm tiếp trên điện thoại thật: Bluetooth, rút tai nghe/noisy, media button tai nghe, lockscreen từng nút, OEM foreground lifecycle. Cần đo riêng queue lớn, reboot và đầy đủ source switching trong điều kiện mạng khác. Đây là nghiệm thu bổ sung, không yêu cầu xóa dữ liệu để thử.

Không ZIP/release/AAB/commit/push hoặc tự TASK11.
