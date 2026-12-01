# Dynamic Color

- Full Player và Lyrics lấy ảnh bìa từ cùng đường nạp artwork hiện có. Lấy ảnh và phân tích trên executor ảnh. Bộ phân tích thu nhỏ bitmap xuống 32 × 32, bỏ điểm ảnh trong suốt, quá tối hoặc gần xám, rồi chấm các cụm màu theo tần suất, độ bão hòa và độ sáng để lấy màu chủ đạo, màu đậm và màu dịu.
- Cache LRU chứa tối đa 32 bộ màu, khóa gồm URI của track và URI artwork nếu có. Cache giữ số màu, không giữ bitmap hay Activity. Ưu tiên dùng cache khi quay lại bài đã thấy. `Ui.cover` xác thực mã yêu cầu gắn với ImageView trước khi giao cả ảnh lẫn màu, tránh nhận kết quả cũ khi đổi bài. Tiến độ không lên lịch phân tích lại.
- Gradient có ba điểm dừng. Điểm trên pha nhiều màu ảnh hơn, điểm giữa pha nhẹ và điểm cuối dùng màu canvas, `#0B0D0C` trong chế độ tối. Bộ trộn giảm mức pha khi chữ phụ chưa đạt tỷ lệ tương phản 4,5:1. Accent của nút và theme toàn app giữ nguyên.
- Thiếu ảnh, ảnh lỗi hoặc ảnh không cho màu phù hợp trở về gradient xanh than của TASK 05A. Kết quả mới chuyển trong 320 ms nếu hệ thống cho phép animation. Với bài chưa có cache, gradient chờ ở màu mặc định. Mục **Giao diện → Màu nền theo ảnh bìa** mặc định bật và lưu trong preferences hiện có.
