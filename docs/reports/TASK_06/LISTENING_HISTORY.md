# Lịch sử nghe

Lịch sử hiển thị từng lượt nghe Local, theo ngày phục vụ giao diện Hôm nay, Hôm qua, 7 ngày gần đây và các ngày trước. Nhóm tuần nằm sau hai nhóm ngày riêng. Thời điểm dùng múi giờ thiết bị. Một mốc legacy chỉ xuất hiện khi track chưa có Listening Event mới. Nó không có thời lượng nghe và không tham gia bộ đếm lượt đủ điều kiện.

Nghe gần đây lấy bảng listening_history đã có, một mốc mới nhất mỗi TrackKey và giới hạn danh sách Home. Người dùng có thể phát lại từ lịch sử, thêm vào Favorites hoặc Playlist. Lệnh xóa từng mục cập nhật mốc gần đây từ event còn lại hoặc bỏ mốc nếu hết. Xóa toàn bộ có xác nhận và xóa cả hai bảng lịch sử trong cùng transaction. Playlist, Favorite, dữ liệu bài và Lyrics vẫn giữ nguyên.
