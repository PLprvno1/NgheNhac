# Giới hạn

- Bản debug chứa khóa Tavily. BuildConfig và Git ignore không ngăn được việc trích xuất khóa từ APK. Khóa và APK debug chỉ dùng cho đồ án. Bản release cấu hình trường Tavily rỗng.
- Kiểm tra quota Android áp dụng cho đường gọi của ứng dụng. Tavily vẫn quản lý mức sử dụng thực tế của tài khoản và khóa. Số credit báo trong phản hồi có thể lệch với bộ đếm Usage đang cập nhật.
- Kết quả dựa vào chỉ mục Tavily. SoundCloud quyết định quyền nhúng, khu vực phát và preview. Không thêm kết quả từ danh mục khi mạng tìm kiếm lỗi.
- Điện thoại thật được ghi NOT_TESTED nếu ADB chỉ có Emulator.
