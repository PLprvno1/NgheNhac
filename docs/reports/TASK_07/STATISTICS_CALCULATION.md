# Quy tắc tính thống kê

- Tổng thời gian là SUM(listenedMs) của event nhạc thiết bị có thời lượng dương. Tracker chỉ cộng thời gian thực đang phát. Pause, buffering, audio focus gián đoạn và thời gian nhảy qua khi seek đều nằm ngoài phép cộng.
- Lượt nghe đủ điều kiện dùng cờ qualified đã lưu, gồm quy tắc nghe thực từ 30 giây và ngoại lệ bài ngắn tại điểm kết thúc. Repeat One do tracker ghi thành các event riêng. Event đang mở tính theo checkpoint. Khi mở lại service sau process death, event gián đoạn được kết thúc tại checkpoint.
- Tổng bài và tổng nghệ sĩ chỉ tính các mục có ít nhất một lượt đủ điều kiện. Nghệ sĩ thiếu metadata vẫn được cộng vào tổng bài, thời gian và lượt; không xếp hạng nghệ sĩ. Tên nghệ sĩ thu gọn khoảng trắng và không phân biệt hoa thường, giữ dấu nguyên vẹn. Lịch sử legacy chỉ dùng trong Lịch sử nghe.
- Bộ lọc lấy ngày lịch tại múi giờ thiết bị. Biên đầu ngày tính bao gồm, biên cuối tính loại trừ. Toàn bộ event thuộc ngày bắt đầu kể cả khi qua nửa đêm. Tất cả mở rộng tổng quan và xếp hạng cho toàn kỳ, biểu đồ hiển thị 30 ngày gần nhất. Ngày trống bằng 0.
- Top 5 xếp theo lượt đủ điều kiện hoặc tổng thời gian. Hòa điểm dùng chỉ số còn lại rồi TrackKey hoặc tên nghệ sĩ chuẩn hóa. Tab theo thời gian có thể hiển thị mục chưa đủ lượt nhưng đã nghe hơn 0 ms.
