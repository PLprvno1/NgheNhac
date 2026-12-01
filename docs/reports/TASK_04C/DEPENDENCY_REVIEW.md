# Kiểm tra dependency NewPipe Extractor

- Pin **v0.27.1** (commit tag `6ce85c1af05bbb854bae73f8936fd9f75bb8f9e1`). Tọa độ đã thử trên Maven Central trả 404. JitPack trả POM 200 cho `com.github.TeamNewPipe:NewPipeExtractor:v0.27.1`. Init script opt-in giới hạn JitPack ở hai module NewPipe Extractor và nanojson. [Release](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.1) · [POM](https://jitpack.io/com/github/TeamNewPipe/NewPipeExtractor/v0.27.1/NewPipeExtractor-v0.27.1.pom)
- Upstream dùng Java toolchain 17, cùng mức với NgheNhac. Probe build với Gradle 9.5.0, AGP 9.3.3, JDK 17, compile SDK 37 và minSdk 24 của app. D8 đóng gói debug thành công. Hai test trên public Java model đạt trên JVM. Kết quả D8 chưa đánh giá toàn bộ hành vi runtime thư viện trên Android API 24. [Upstream build](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/build.gradle.kts) · [Extractor build](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/extractor/build.gradle.kts)
- POM khai báo runtime nanojson `e9d656d…`, jsoup 1.24.1, jsr305 3.0.2, protobuf-javalite 4.36.2, rhino và rhino-engine 1.8.1. Version catalog upstream ghi Rhino 1.9.0 yêu cầu Android 26 trở lên. Probe dùng bản pin tương ứng và chỉ khởi tạo mô hình dữ liệu tổng hợp. [Version catalog](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/gradle/libs.versions.toml)
- NewPipe Extractor là **GPL-3.0-or-later**. Nếu phân phối bản kết hợp với thư viện, cần đánh giá phạm vi tác phẩm kết hợp, giấy phép tương thích, notices và cung cấp Corresponding Source khi GPL áp dụng. Giấy phép thư viện và quyền dùng dịch vụ YouTube là hai điều kiện độc lập. Probe nằm ngoài cấu hình mặc định. [Giấy phép upstream](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/LICENSE) · [GNU GPL v3](https://www.gnu.org/licenses/gpl-3.0.html)

Lệnh chạy probe cục bộ từ thư mục project.

```powershell
.\gradlew.bat -I app/src/debug/tools/newpipe-probe.init.gradle :app:assembleDebug :app:testDebugUnitTest --no-configuration-cache
```

Build debug thông thường dùng `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`. Phép thử emulator dùng APK chuẩn, đã xác minh DEX không có NewPipe.
