# Thay đổi TASK 04D

- Rà lại API công khai của NewPipe Extractor v0.27.1 và điểm tiếp nhận media trong `AudioPlaybackService`.
- Chạy một smoke test JVM với transport bị vô hiệu hóa để xác định chính xác ranh giới giữa xử lý ID và lấy thông tin stream.
- Thêm interface, result, mã lỗi, adapter nhận `StreamInfo` có sẵn và bộ chọn audio progressive trong probe opt-in. Không có lời gọi tải dữ liệu trong adapter.
- Bổ sung delivery method, seekability và thời hạn tùy chọn cho descriptor debug. Constructor cũ tiếp tục phục vụ fixture hiện tại.
- Thêm sáu test selector/resolver offline và cập nhật báo cáo cùng ZIP. Đường phát và queue của ứng dụng chưa nối adapter.
