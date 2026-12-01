# Home cá nhân hóa

Giữ header, tìm nhanh và các lối vào thư viện/online. Thêm Dành riêng cho bạn, mô tả nguồn dữ liệu, Daily Mix, grid 2×2 gồm Yêu thích phát lại / Nghe nhiều nhất / Nhạc mới thêm / Đã lâu chưa nghe, và Wrapped.

Bốn tile dùng surface theo theme, icon màu tím/xanh lam/vàng/hồng, góc bo 12dp. Accent điều khiển chính giữ xanh lá. Nội dung online được chuyển xuống dưới phần thư viện local để ưu tiên nghe cá nhân; không xóa YouTube hay SoundCloud.

Filter Tất cả/Offline lưu lựa chọn cục bộ. Chuyển Offline gọi clear/cancel HomeViewModel và ẩn discovery online; không gọi Tavily hoặc YouTube Data API trong nhánh Offline. Discovery online có thể tải khi chọn lại Tất cả nếu consent cũ còn hiệu lực.

Khi tắt cá nhân hóa, Home ẩn panel đề xuất, giữ thư viện/recent/playlist/continue và Wrapped. Khi chưa có file, giải thích và dẫn qua thư viện/quét nhạc; không tạo mix giả. Khi chưa có lịch sử, chỉ nói đề xuất sẽ tốt hơn sau khi nghe.

Đã tắt Wi-Fi + data, xác nhận không có default network, vẫn mở Home/Daily Mix và phát MP3 local. Ảnh 01 và 10 là capture thật. Thứ tự cuối: header → tìm/filter → cá nhân hóa/Wrapped → lối tắt/Continue → thư viện/recent → discovery online.
