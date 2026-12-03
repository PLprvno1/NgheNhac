# Hướng dẫn sử dụng NgheNhac

## 1. Cài đặt

**Yêu cầu:** Android 7.0 (API 24) trở lên, kiến trúc `arm64-v8a` (điện thoại thật) hoặc `x86_64` (emulator).

| APK | Khi nào dùng |
|---|---|
| Demo `app/build-demo/outputs/apk/debug/app-debug.apk` (≈ 58 MB) | Trình diễn đầy đủ: SoundCloud phát nền, tải nhạc |
| Standard `app/build-standard/outputs/apk/debug/app-debug.apk` | Bản nhẹ: không có Python, không tải nhạc |

Cài qua USB:

```powershell
adb install -r app-debug.apk
```

Hoặc chép APK vào máy và mở để cài (cần bật "Cài ứng dụng không rõ nguồn gốc"). Demo và Standard có cùng package `com.example.nghenhac`, nên cài đè giữ nguyên dữ liệu.

> APK là bản **debug**, có chứa API key demo. Chỉ dùng để chấm/trình diễn, không đăng công khai.

### Cấu hình để tự build (nếu cần)

1. JDK 17, Android SDK 37.
2. Tạo `youtube.local.properties` với dòng `youtube.apiKey=<khoá YouTube Data API v3>` và `tavily.local.properties` với `tavily.apiKey=<khoá Tavily>`, theo mẫu `*.example`. Thiếu khoá thì tìm kiếm YouTube/SoundCloud báo lỗi; các chức năng khác vẫn chạy.
3. Đặt `app/google-services.json` của project Firebase (bật provider Email/Password).
4. Build:
   - Demo: `.\gradlew.bat :app:assembleDebug`
   - Standard: `.\gradlew.bat -PdemoDownloads=false :app:assembleDebug`

## 2. Lần đầu mở app

1. Cấp quyền **Âm nhạc và âm thanh** (để đọc nhạc trên máy) và **Thông báo** (notification phát nhạc).
2. Màn **Đăng nhập** có ba lựa chọn:
   - **Sử dụng không cần đăng nhập** (Khách): dữ liệu lưu trên máy.
   - **Đăng nhập** bằng email/mật khẩu, hoặc **Tạo tài khoản** (tên hiển thị ≥ 2 ký tự, mật khẩu ≥ 6 ký tự).
   - **Quên mật khẩu**: Firebase gửi email đặt lại.

## 3. Chức năng chính

| Màn hình | Thao tác |
|---|---|
| **Trang chủ** | Tìm nhanh, lối tắt (Yêu thích, Nhạc đã tải, Nghe gần đây, Daily Mix), "Xem playlist thông minh", danh sách nghe gần đây. |
| **Tìm kiếm** | Chọn nguồn **SoundCloud / YouTube / Thiết bị**, nhập từ khoá. Chạm vào bài để phát; nút ⋮ để thêm vào queue, playlist, yêu thích hoặc tải (Demo). |
| **Thư viện** | Tab Tất cả / Bài hát / Nghệ sĩ / Album / Thư mục; sắp xếp; tìm không dấu; chọn nhiều bài; nút **+** để tạo playlist; nhập file hoặc thư mục trong Cài đặt → "Quét và nhập nhạc". |
| **Yêu thích** | Bài đã thả tim (Local và SoundCloud). |
| **Mini Player / Đang phát** | Phát/dừng, bài trước/sau, tua, ±10 s, tốc độ, shuffle, repeat, Lời bài hát, Hàng đợi (kéo thả để đổi thứ tự), hẹn giờ ngủ. |
| **Playlist** | Phát tất cả, phát ngẫu nhiên, thêm bài, sửa tên/mô tả/ảnh bìa, kéo thả, xoá mục. |
| **Cài đặt** | Giao diện Sáng/Tối/Theo hệ thống, Equalizer, Visualizer, Trình quản lý tải xuống, Cá nhân hoá, Wrapped, Về NgheNhac, Điều khoản. |
| **Tài khoản** (biểu tượng người) | Thông tin, số liệu, đổi tên, **Nhập dữ liệu Khách**, Chuyển tài khoản, Đăng xuất. |

**Phát nền:** khi đang phát nhạc Local hoặc SoundCloud (Demo), có thể về Home hoặc tắt màn hình; điều khiển nằm ở notification và màn hình khoá. Riêng YouTube chỉ phát khi màn hình phát YouTube đang mở.

**Tải nhạc (Demo):** chọn ⋮ → **Tải xuống**. Theo dõi trong Cài đặt → Trình quản lý tải xuống. File lưu ở `Music/NgheNhac/` và tự xuất hiện trong Thư viện. Bài SoundCloud đã tải sẽ phát offline.

## 4. Xử lý lỗi thường gặp

| Hiện tượng | Nguyên nhân / cách xử lý |
|---|---|
| "Mất kết nối hoặc SoundCloud phản hồi chậm" | Kiểm tra mạng rồi thử lại. Bài đã tải vẫn phát offline. |
| SoundCloud mở trang/Widget thay vì phát nền | Đang dùng bản Standard, hoặc bài là playlist/private. Dùng bản Demo cho track public. |
| Bài SoundCloud bị bỏ qua, báo "chỉ nghe thử 30 s" hoặc "bị chặn" | Chủ sở hữu giới hạn bài (`SNIP`/`BLOCK`); app không vượt qua giới hạn này. |
| Tìm YouTube/SoundCloud báo hết hạn mức | Hết quota YouTube trong ngày hoặc hết credit Tavily. Thử lại sau hoặc dùng khoá khác khi build. |
| Thư viện trống | Chưa cấp quyền Âm nhạc: Cài đặt Android → Ứng dụng → NgheNhac → Quyền. |
| Không có notification | Cấp quyền Thông báo (Android 13+). |
| Visualizer không chạy | Cần quyền Micro (`RECORD_AUDIO`); app chỉ dùng để đọc phổ âm thanh đang phát. |
| Đăng nhập báo lỗi mạng hoặc sai thông tin | Kiểm tra mạng, email, mật khẩu; dùng "Quên mật khẩu" nếu cần. |
| Đăng nhập trên máy khác thấy trống | Thiết kế hiện tại: dữ liệu chỉ lưu trên máy, chưa có đồng bộ đám mây. |
