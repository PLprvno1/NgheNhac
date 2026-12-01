# Playlist

Tạo playlist trống hoặc từ một bài, nhập tên đã trim tối đa 100 ký tự và mô tả tối đa 500 ký tự. Sửa tên, mô tả hoặc ảnh giữ nguyên ID playlist. Trình chọn ảnh Android cấp quyền theo từng tệp. Ảnh tùy chọn được lấy mẫu, crop 384 × 384 và lưu bản JPEG trong bảng riêng. Thay ảnh ghi đè đúng cover của playlist. Kiểu tự động lấy tối đa bốn artwork gốc của nhạc cục bộ, ghép ngoài luồng giao diện, với cache LRU giới hạn 6 MiB. Một ảnh dùng nguyên bố cục; thiếu ảnh dùng đồ họa của NgheNhac.

Bottom Sheet thêm bài theo từng playlist, hiện tên, ảnh, số bài và trạng thái đã có. Có thể chọn nhiều playlist; batch ghi trong transaction. Playlist Detail có thể chọn nhiều bài từ thư viện cùng lúc. Thao tác thêm bỏ qua bài đã có. Các mục trùng từ schema cũ giữ được từng entry và xóa độc lập.

Thứ tự thủ công được ghi bằng transaction theo danh sách entry ID hiện tại. DAO chặn kết quả đến muộn nếu thứ tự gốc đã đổi. Reorder lưu lại toàn bộ các position qua xóa/chèn trong một transaction để tránh đụng khóa. Sort tạm dùng danh sách hiển thị và chỉ ảnh hưởng queue mới khi chọn phát. Play All chọn đầu danh sách; Shuffle Play chọn bài mở đầu và bật Shuffle thực của Media3. Bài mất URI bị đánh dấu và có thể xóa khỏi playlist; phiên mới xác minh quyền đọc và báo số mục bị bỏ qua.
