# Giới hạn

- Lịch sử chi tiết chỉ lấy dữ liệu từ Media3 cục bộ. Mốc lịch sử schema 1 không có thời lượng nghe hoặc số lượt.
- Khi bị buộc dừng, đoạn chưa tới checkpoint cuối có thể không được ghi. Khôi phục paused tạo lượt mới khi phát thực tế.
- Bookmark YouTube hiện hỗ trợ video công khai có thể mở qua IFrame. Bookmark SoundCloud theo giới hạn debug/foreground và đường release hiện có. Khả năng phát có thể đổi theo nhà cung cấp.
- Khi URI bị mất quyền, có thể nhập lại bản nhạc qua Thư viện và sửa playlist thủ công. Bản sao playlist đang phát vẫn theo Timeline cũ.
- Artwork tự động tìm trong tối đa 24 mục đầu playlist để giới hạn thời gian đọc tệp. Thời điểm thêm ở các mục legacy có thể không xác định.
