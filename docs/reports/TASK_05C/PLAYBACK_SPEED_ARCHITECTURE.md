# Tốc độ và tua Media3

Full Player và Lyrics dùng cùng hàng điều khiển gồm tua lùi, tốc độ và tua tới. Bottom Sheet có bảy mức từ 0.5x đến 2.0x và cho đặt lại 1.0x. Mục đã chọn phản ánh `MediaController.getPlaybackParameters()`. Pitch được đặt bằng 1.0. Việc đổi tốc độ giữ vị trí, UUID phiên, queue, Shuffle và Repeat. Các bài tiếp theo trong cùng phiên kế thừa tốc độ. Một lần **Phát ngay** từ danh sách tạo Timeline mới và đặt lại 1.0x. Tốc độ không ghi vào snapshot. Khôi phục mở ở 1.0x và Pause.

Lệnh tua gửi media ID của mục đang hiển thị sang dịch vụ. Trên luồng của ExoPlayer, dịch vụ kiểm tra lại ID, khả năng tua và owner trước khi đọc vị trí. Mốc đích được chặn tại 0 và thời lượng thực nếu biết. Việc giữ phép tính trong dịch vụ tránh để lệnh chờ từ bài cũ làm tua nhầm bài mới. Full Player, Mini Player và Lyrics phản ánh cùng phiên Media3. [Tài liệu Media3 Player](https://developer.android.com/reference/androidx/media3/common/Player)
