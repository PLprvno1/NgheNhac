# Giới hạn

- Live SoundCloud Search phụ thuộc Tavily. Laptop hiện thiếu tệp cấu hình cục bộ. Test controlled xác minh phân trang, dedup, giới hạn oEmbed và TTL, còn UI thật xác minh thông báo thiếu cấu hình.
- Phân trang SoundCloud chỉ mở thêm các mục trong tập kết quả Tavily đã tải. Endpoint hiện có không cung cấp token cho trang tiếp theo.
- Smoke test dùng Pixel_4 hiện có. Room trên laptop bắt đầu với schema 3 và các bảng nghiệp vụ trống. So schema, integrity và cleanup fixture không thay thế một lượt kiểm tra trên dữ liệu đã sử dụng từ máy cũ.
- Artwork bị lỗi hoặc bị hoãn khi hàng đợi đạt giới hạn sẽ hiện placeholder. TTL index cục bộ có thể làm Search thấy thay đổi từ bên ngoài chậm tối đa 15 giây nếu chưa bấm Làm mới.
- Mạng live chỉ được đo với số truy vấn nhỏ. Timeout, 429 và quota được kiểm tra theo điều kiện kiểm soát.
