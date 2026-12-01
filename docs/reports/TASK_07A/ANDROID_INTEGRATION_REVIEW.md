# Lựa chọn tích hợp Android

Project dùng Java 17, XML, AGP 9.3.3, minSdk 24, targetSdk 37, Media3 1.11.1 và Room 3 sau migration.

- **Native Java** phù hợp để tải HTTPS, kiểm tra bằng Android SDK và phát lại bằng Media3 sẵn có. APK không thêm runtime hoặc dependency native cho tải MP3 gốc. App debug được chạy trên x86_64. Nhánh Java dùng Android framework chung cho arm64-v8a, chưa có phép thử trên ARM.
- **Chaquopy 17.2** công bố AGP 7.3.x–9.5.x, minSdk 24, hỗ trợ arm64-v8a và x86_64. Mỗi ABI thêm vài MB trước phụ thuộc native. Phần điều khiển downloader và UI Tkinter/BAT vẫn cần port, Python cũng không tự cung cấp FFmpeg cho Android. Không tích hợp plugin và không phát sinh giấy phép runtime bổ sung. [Tài liệu Chaquopy](https://chaquo.com/chaquopy/doc/current/android.html)
- **Encoder MP3** có thể dùng nguồn FFmpegKitNext hoặc libmp3lame tích hợp NDK, cần kiểm tra cấu hình thư viện, ABI và nghĩa vụ license trước phân phối. Nhánh hiện tại hoàn thành tải MP3 có sẵn. [FFmpegKit và FFmpegKitNext](https://github.com/arthenica/ffmpeg-kit), [Giấy phép FFmpeg](https://ffmpeg.org/legal.html)
- **Tác vụ nền** dùng foreground service dataSync cho phiên user đã xác nhận, độc lập với AudioPlaybackService. UIDT là lựa chọn trực tiếp cho Android 14+ và cần đường tương thích minSdk 24. WorkManager phù hợp nếu công việc có thể hoãn và cần lập lịch. [Android data transfer options](https://developer.android.com/develop/background-work/background-tasks/data-transfer-options)

