# Việc người dùng cần quyết định – TASK 15A

1. ~~Dữ liệu test còn trong Room~~ **Đã xử lý:** người dùng đồng ý xóa; Room trở về đúng số liệu trước TASK 15A (xem TEST_RESULTS).
2. **Mở rộng catalog tải SoundCloud.** Muốn thêm bài, cần một nguồn tải độc lập có giấy phép rõ ràng (trang của nghệ sĩ hoặc kho có giấy phép), cùng bản ghi với SoundCloud và `license` trên SoundCloud không mâu thuẫn. Có thể mở rộng thêm thư viện Scott Buckley theo cùng quy trình (`logs/catalog-pairing-evidence.json` là mẫu).
3. **Tải file gốc trực tiếp từ SoundCloud** cần phương thức xác thực hợp lệ: app đăng ký với SoundCloud (cần Artist Pro), OAuth của người dùng, và uploader bật tải. Task không tự đăng ký hay mua gói.
4. **Kiểm thử trên điện thoại thật:** thiếu dung lượng thật, tai nghe/Bluetooth, tiết kiệm pin.
