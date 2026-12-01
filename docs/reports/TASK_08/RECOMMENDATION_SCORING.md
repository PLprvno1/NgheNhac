# Công thức xếp hạng

Giữ trọng số đề xuất: tần suất 0,30; thời gian nghe 0,20; gần đây 0,15; Favorite 0,20; nghệ sĩ 0,15.

Với N(x,max)=ln(1+x)/ln(1+max):

- F: qualified plays trong 30 ngày, N(plays,maxPlays).
- T: listenedMs thực trong 30 ngày, N(time,maxTime); không dùng duration của file.
- R: exp(-max(0,now-lastListening)/14 ngày), từ lịch sử thực toàn kỳ.
- L: 1 nếu Favorite, còn lại 0.
- A: N(tổng qualified plays của nghệ sĩ trong 30 ngày,maxArtist).

Score=(0,30F+0,20T+0,15R+0,20L+0,15A)/tổng trọng số tín hiệu có dữ liệu. Tín hiệu thiếu trên toàn bộ profile bị bỏ và chuẩn hóa lại. Tất cả thành phần thuộc 0–1. Chuẩn hóa artist gộp khoảng trắng/hoa thường, giữ dấu tiếng Việt; artist trống không tạo affinity.

Cold start: Favorite ưu tiên; nếu chưa có tín hiệu nào, điểm nhẹ theo timestamp thêm thật: 0,1/(1+số ngày từ lúc thêm). Khi toàn kỳ chưa có nghe, timestamp thật dùng phá hòa trước TrackKey. Thiếu timestamp không tự gán ngày hiện tại.

Daily Mix đa dạng nghệ sĩ bằng chọn ứng viên tiếp theo khác nghệ sĩ vừa phát nếu có, giữ các bài còn lại. Tie-break TrackKey ổn định, tối đa 30. Cache giữ nguyên thứ tự còn đọc được trong ngày kể cả khi điểm đổi và bài rơi khỏi top 30 mới. Làm mới chủ động, đổi ngày/múi giờ, Favorite/exclusion hoặc xóa lịch sử cho phép tái tạo.

Lý do lấy từ dữ liệu: Favorite; thường nghe khi có ít nhất hai lượt, đã nghe khi chỉ một lượt; affinity nghệ sĩ; ≥14 ngày chưa nghe; có ngày thêm thật; hoặc khám phá thư viện. Pause và Seek không là tín hiệu không thích. Không suy đoán genre, tuổi, giới tính hay tâm trạng. Không có mô hình ML/LLM.
