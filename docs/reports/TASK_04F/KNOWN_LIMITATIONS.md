# Giới hạn đã biết

- Thời lượng Widget trả về có thể bằng thời lượng công bố ngay cả khi nội dung chỉ phát khoảng 30 giây. Phân loại trọn bài dựa trên tua gần cuối và vị trí tại FINISH.
- Nội dung và mức truy cập có thể thay đổi theo bài, tài khoản, khu vực và thiết bị. Dữ liệu trong báo cáo là kết quả tại thời điểm smoke test.
- PoC hỗ trợ URL HTTPS đầy đủ của bài và playlist công khai. Hồ sơ nghệ sĩ được kiểm tra ở endpoint oEmbed. Màn phát chỉ nhận bài hoặc playlist. Link rút gọn, URL kèm tham số và tài khoản riêng tư nằm ngoài luồng thử nghiệm.
- Giao diện tìm qua Intent mở SoundCloud. Tìm toàn danh mục bằng REST nằm ngoài ngân sách và cần quyền API phù hợp.
- Mini Player, MediaSession control, notification và phát nền của SoundCloud nằm ngoài PoC. Khi quay lại màn Widget, người dùng chủ động bấm phát.
- Android chỉ liệt kê 20 mục đầu trong hộp chọn của playlist. Widget có thể hiện lời mời mở ứng dụng SoundCloud hoặc lựa chọn nghe trong trình duyệt. PoC giữ nguyên các thành phần do SoundCloud hiển thị.
- Chưa có URL công khai được người đăng xác nhận là chủ động tắt nhúng để phân biệt trường hợp này với 404, 403 hoặc nội dung đã gỡ.
