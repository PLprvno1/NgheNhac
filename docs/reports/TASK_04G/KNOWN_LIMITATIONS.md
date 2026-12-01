# Giới hạn

- Widget trong sản phẩm đa nguồn cần xác minh thêm. Luồng phân phối mở SoundCloud chính thức và bản debug giữ trình phát nhúng riêng. [Điều khoản SoundCloud](https://developers.soundcloud.com/docs/api/terms-of-use#content-and-privacy)
- Nội dung có thể đổi trạng thái theo người đăng, khu vực và tài khoản. Metadata oEmbed xác nhận URL nhúng được trả về tại thời điểm kiểm tra. Các mục chưa nghe giữ trạng thái chưa xác định.
- Liên kết rút gọn hỗ trợ miền `on.soundcloud.com` và đích permalink công khai. Redirect sang profile, đăng nhập hoặc host ngoài phạm vi sẽ hiện lỗi có hướng dùng URL đầy đủ.
- Kết quả tìm trong NgheNhac chỉ thuộc danh mục tuyển chọn. Tìm toàn danh mục REST đang **BLOCKED**.
- Playlist hiện tối đa 1.000 mục từ Widget API. Hàng thiếu tiêu đề vẫn giữ đúng số thứ tự và bị vô hiệu hóa.
- Khôi phục vị trí áp dụng trong vòng đời Activity và state hệ thống. Mở permalink mới bắt đầu phiên khác. SoundCloud Mini Player và phát nền ở trạng thái **NOT_TESTED**.
- Có lần oEmbed trả thành công nhưng Widget chờ quá thời gian tải. Màn hình có lỗi và nút Thử lại. Phiên mở lại đã tải được cùng bài.
