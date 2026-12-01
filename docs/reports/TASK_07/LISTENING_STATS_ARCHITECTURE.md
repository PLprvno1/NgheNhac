# Kiến trúc thống kê

AudioPlaybackService tiếp tục dùng ListeningTracker của TASK 06. LibraryDao đọc listening_events đã ghi cùng metadata từ local_tracks bằng TrackKey. ListeningStatsViewModel đọc và tính trên libraryWorker, bỏ kết quả cũ khi đổi bộ lọc nhanh và cập nhật khi Room báo bảng liên quan thay đổi. Sau xóa lịch sử, thống kê phản ánh dữ liệu còn lại.

ListeningStatsActivity mở từ Thư viện, hiển thị phạm vi, ngày hoạt động, hai chế độ biểu đồ và hai bảng xếp hạng. Từ màn hình có thể đến Lịch sử nghe. Chạm một bài trong bảng xếp hạng mở thông tin về bài đã nghe.

Room schema 2. TASK 07 thêm truy vấn đọc và dùng lại bảng, entity, migration cùng Playback Snapshot hiện tại. Dữ liệu kiểm thử tổng hợp dùng Room in-memory độc lập. Kiểm tra với dữ liệu thực chỉ đọc các checkpoint do Media3 tạo khi phát fixture trên lab emulator.
