# Thay đổi TASK 04B

- Thêm màn Streaming PoC ở `app/src/debug` với phát MP3 trực tiếp, tìm bản thu đã duyệt qua Wikimedia Commons và phát từ server loopback với audio tự tạo bằng FFmpeg.
- Tái sử dụng queue Media3, MediaController, AudioPlaybackService, Full Player và Mini Player. Queue PoC chỉ nhận bốn URL cố định từ controller cùng app trong debug. Sau khi restart, snapshot tiếp tục khôi phục queue local. Nhạc PoC không ghi lịch sử hoặc snapshot.
- Bổ sung kiểm chứng Android và khảo sát source/điều khoản có dẫn nguồn. TASK 00–04 giữ báo cáo gốc, applicationId và schema dữ liệu.
