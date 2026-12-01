# Cấu hình build cuối

## Demo mặc định
```powershell
.\gradlew.bat --offline :app:assembleDebug
# Hoặc build và cài vào emulator:
.\tools\build-debug.ps1 -Install
```
Không cần nhập ba resolver flags mỗi lần. Settings mặc định đưa pythonresolver vào debug; YouTube Direct và SoundCloud original-only được bật. SoundCloud vẫn phải báo unavailable khi server401, không coi bật flag là hỗ trợ tải thành công.

APK: app/build-demo/outputs/apk/debug/app-debug.apk.
Python khởi tạo khi cần, không khởi tạo ở Application/Home. local.properties có resolver.buildPython cho interpreter build cục bộ; runtime Android dùng Chaquopy, không dùng executable đó.

## Dự phòng không Python
```powershell
.\gradlew.bat --offline -PdemoDownloads=false :app:assembleDebug
# Hoặc:
.\tools\build-debug.ps1 -Standard -Install
```
APK: app/build-standard/outputs/apk/debug/app-debug.apk.
Giữ package/signature/database; không tạo applicationId khác. Local MP3, mini player, notification, nghe online cũ và HTTPS file vẫn hoạt động. File đã tải bằng Direct vẫn mở từ Player khi offline dù resolver bị tắt.

Hai output directories tách biệt giúp chuyển profile không mang state D8/ZIP incremental cũ sang profile kia. Đã quan sát và sửa lỗi D8 từ folder build dùng chung; không yêu cầu clean mỗi lần. APK app/test phải cùng profile. Các flags09A/09C/09D cũ vẫn có thể override cho nghiên cứu, không cần cho demo thường ngày.

## Version
Giữ minSdk24, target/compile37, AGP9.3.3, Room schema3, Media3 1.11.1, Chaquopy17.2.0, Python runtime3.13.16, yt-dlp2026.11.23, LAME4.0. Không cài SDK/CLI/API service mới hoặc tạo runtime thứ hai. Release tắt resolver, nhưng TASK09E không build release/AAB.

## Kích thước và RAM
Số đo cuối trong logs/build-metrics.json. APK đo trực tiếp từ output riêng từng profile; ZIP của bản gọn không có Python/Chaquopy entries. PSS là mẫu cùng process trước/sau yêu cầu runtime.status, không phải peak RAM hay benchmark. Cache Python cũ có thể còn trong data khi đổi profile; bản gọn không nạp nó.

Đã đổi profile, install -r và kiểm tra local-first/native playback. Emulator từng ngắt kết nối; khởi động lại cùng AVD với RAM2GiB, không wipe, sau đó đo/kiểm tra tiếp. Các mẫu PSS cuối được ghi rõ trong log.
