# Giới hạn còn lại – TASK 15 FINAL

1. **Bắt đầu event chậm khoảng 1 giây.** Khi một bài stream vẫn mang metadata dự phòng lúc bắt đầu phát, event chỉ bắt đầu sau khi resolver điền metadata thật, nên khoảng 1 s đầu không được tính.
2. **Hai mục "Hiraeth" trong Daily Mix.** Bản tải (`LOCAL:`) và bài SoundCloud (`SOUNDCLOUD:`) là hai identity riêng, nên có thể cùng xuất hiện trong một mix. Đây là thiết kế cố ý: không ghép theo tên.
3. **Ứng viên SoundCloud cho Recommendation** chỉ gồm bài đã nghe, yêu thích hoặc có trong playlist. Không có khám phá bài mới từ SoundCloud (không thêm API hay backend).
4. **Standard** vẫn hiển thị bài SoundCloud trong lịch sử, đề xuất và Wrapped; khi phát thì mở Widget, hoặc bỏ qua bài đó khi phát hàng loạt (MixedQueue của 15B.3).
5. **Thống kê YouTube (IFrame)** vẫn không được ghi nhận, giữ nguyên như trước.
6. Các lỗi legacy của suite 109 test giữ nguyên như các task trước; không thuộc phạm vi task này.
