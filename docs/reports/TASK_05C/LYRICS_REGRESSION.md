# Hồi quy Lyrics

Vị trí dùng `MediaController.getCurrentPosition()`, kể cả khi tốc độ khác 1.0x. Observer đồng bộ trên gián đoạn vị trí và theo nhịp lấy mẫu 125 ms đang có. Phần tính mốc, LRC/TXT, offset theo TrackKey và Dynamic Color của TASK 05B tiếp tục được dùng. Hàng tốc độ và tua xuất hiện ngay trên Lyrics, dùng chung lệnh Media3 với Full Player.

Khi đổi bài, Activity cập nhật TrackKey và xóa trạng thái lời cũ trước khi đọc lời mới. Khi Repeat One, Media3 giữ media ID và trở về đầu, phép tìm nhị phân tính lại dòng hiện tại từ vị trí này. Nhảy xa trong danh sách đưa dòng vào viewport ngay để giảm trễ khi quay từ cuối về đầu. Cuộn theo các dòng liền kề vẫn dùng animation. Activity dừng lấy mẫu khi đóng màn và khi Pause. Xoay màn kết nối lại MediaSession và đọc lời đã lưu.
