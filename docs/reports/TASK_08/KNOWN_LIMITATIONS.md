# Giới hạn còn lại

- Đề xuất chỉ từ file local/download còn đọc được. Bookmark online không vào Media3; Wrapped không đo IFrame/Widget.
- Không có timestamp thêm đáng tin từ một số SAF provider: bài vẫn ở Daily/Favorite nhưng không tự gán timestamp để vào Nhạc mới thêm.
- Dữ liệu Emulator chỉ hai ngày, hai bài và một artist qualified ở snapshot đối chiếu; không có cơ sở làm top5 đầy đủ hay kết luận sở thích lâu dài.
- Daily Mix tối đa 30. Thay đổi Favorite/exclusion, xóa lịch sử, ngày/múi giờ hoặc refresh chủ động cho phép tính lại. Availability mất đi luôn được loại khi refresh.
- Room invalidation của nghe có thể trễ khoảng 15 giây; vào lại màn/refresh đọc lại ngay. Chưa benchmark thư viện/event hàng chục nghìn mục, không stress test.
- Shared worker đọc metadata provider; tốc độ phụ thuộc số file/provider. Chưa đo hiệu năng trên điện thoại yếu.
- Card dài co tỷ lệ; chưa kiểm tra metadata cực dài. File PNG cache prune >24h khi tạo card tiếp theo, không có job xóa theo đúng thời điểm.
- Share đã xác nhận chooser và header PNG, chưa gửi vào ứng dụng người nhận bên ngoài.
- Story hỗ trợ Previous/Next, không có swipe, streak hay global percentile.
- YouTube chỉ smoke readiness của IFrame. SoundCloud phát và position thật đạt nhưng bước pause cuối bằng UIAutomator bị timeout; không xác nhận đầy đủ mọi điều khiển online.
- Chưa smoke Light/System, TalkBack, font cực lớn, landscape, API 24 hoặc máy arm64 thật trong TASK 08. Nền theme và binary cũ được giữ, không phải chứng cứ chạy thực tế.
- Lint vẫn 14 cảnh báo sẵn có; chi tiết trong logs/lint-summary.txt.
