# Việc cần người dùng thực hiện

Không có thao tác bắt buộc để mở debug build, thử Fixture, phát mẫu YouTube công khai hoặc chọn tệp âm thanh.

## Tạo API key để thử tìm kiếm YouTube thật

**Khi cần** hoàn tất kiểm chứng search online hoặc chọn YouTube cho TASK 01. Cần quyền sở hữu Google Cloud project của bạn để bật API và tạo key.

1. Tạo hoặc chọn project Google Cloud, bật **YouTube Data API v3**, rồi tạo **API key** tại Credentials. Giới hạn API của key về YouTube Data API v3.
2. Chạy `.\gradlew.bat :app:signingReport` và lấy SHA-1 của variant **debug**. Đặt Application restrictions thành **Android apps**, thêm package `com.example.nghenhac` và fingerprint đó. Dùng chính APK đã ký bằng certificate này.
3. Sao chép `youtube.local.properties.example` thành `youtube.local.properties` ở thư mục gốc. Điền key cục bộ, build/cài lại bản debug. Tệp cấu hình thật đã được Git bỏ qua. Key trong APK debug là credential có thể trích xuất nên dùng key riêng cho demo, giới hạn và theo dõi quota.
4. Chọn **YouTube**, đồng ý điều khoản của tính năng YouTube trong app, rồi thử `Nơi Này Có Anh` và `Faded`. Xác nhận danh sách video, thumbnail và mở IFrame từ kết quả. Ưu tiên thiết bị tại Việt Nam nếu có sẵn. Nếu nhận 403, kiểm tra API được bật, hạn chế API, package, SHA-1, quota và mã lý do trả về.

[Google Cloud Console Credentials](https://console.cloud.google.com/apis/credentials) · [Bật YouTube Data API](https://console.cloud.google.com/apis/library/youtube.googleapis.com) · [Giới hạn Android apps](https://docs.cloud.google.com/docs/authentication/api-keys#android_apps)
