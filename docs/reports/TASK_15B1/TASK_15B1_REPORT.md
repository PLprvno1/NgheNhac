# TASK 15B.1 – Unified Track Identity & Metadata

Ngày 02/12/2026. Baseline Git `32f55a3` cùng thay đổi đã có của TASK 15, 15A và phần triển khai dở của TASK 15B.1. Đã đối chiếu báo cáo TASK 10, 14, 15 và 15A với source hiện tại. Laptop dùng JDK Temurin 17, Python 3.12 theo cấu hình Chaquopy và Pixel_4 API 37, serial `emulator-5554`.

Metadata fallback theo từng trường sửa trường hợp chỉ thiếu title hoặc artist mà resolver vẫn ghi đè cả trường đã có dữ liệu. File tải SoundCloud giữ định danh LOCAL và lưu thêm permalink nguồn riêng. Snapshot v1 đọc được dữ liệu cũ, còn Room giữ schema v3. Các lựa chọn Search mới hủy lần mở cũ đang chờ local-first hoặc preflight. [Kiến trúc](TRACK_IDENTITY_ARCHITECTURE.md) · [Các file thay đổi](CHANGELOG.md)

Đã build và kiểm thử Demo, Standard. Demo chạy native AAC HLS trên ExoPlayer và MediaSession hiện có. Kiểm thử liên quan tới danh tính, metadata và đường tải từ nguồn nghệ sĩ được ghi riêng theo ca live, ca có kiểm soát và ca từng lần chạy lại. [Kết quả và bằng chứng](TEST_RESULTS.md)

Room giữ schema v3, kiểm tra toàn vẹn đạt và mọi dòng cũ giữ nguyên nội dung. Bản tải Hiraeth cùng lịch sử phát tương ứng là dữ liệu mới của lượt kiểm thử và được giữ trên emulator. [Đối chiếu dữ liệu](logs/room-verification.json)

Demo đã được cài lại ở cuối task và khởi động thành công. SHA-256 APK đang cài trên Pixel_4 khớp bản Demo bàn giao. Wi-Fi và dữ liệu di động đã được khôi phục về trạng thái bật. [APK bàn giao](logs/handoff.json) · [Ảnh emulator](screenshots/verified-demo-handoff.png)

[Giới hạn](KNOWN_LIMITATIONS.md) · [Việc người dùng cần thực hiện](USER_ACTION_REQUIRED.md)
