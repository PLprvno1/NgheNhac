# Download Engine và vòng đời

`DownloadSourceResolver` nhận khóa nguồn, chuẩn hóa URL HTTPS, chặn host phát nhúng và kiểm tra cả redirect. `TransferService` khởi chạy sau xác nhận. `DownloadRepository` tuần tự hóa đăng ký qua source key duy nhất và dùng hai worker I/O. Mỗi tác vụ có UUID, mã lỗi, byte đã nhận và tổng thực nếu server khai báo.

QUEUED → CONNECTING → DOWNLOADING → VALIDATING → SAVING → COMPLETED. Lỗi hoặc hủy chuyển trạng thái kết thúc riêng. Mỗi lần tải dùng tệp part riêng trong cache. Android xác minh MIME/audio track/duration trước khi tạo MediaStore pending. Service copy, publish và cập nhật Room. Bản hoàn thành được xác thực lại qua URI và kích thước trước khi mở offline.

Retry tải từ đầu, tối đa 3 lần gồm lần đầu. Cancellation được kiểm tra giữa các block; socket đang đợi dữ liệu có thể mất tối đa timeout đọc 15 giây. Tối đa 4 redirect HTTPS và 200 MB/tệp. Service trả START_NOT_STICKY. Startup đọc journal, nhận file đã công bố đúng kích thước hoặc xóa staging và đánh dấu gián đoạn. Thông báo tiến độ cần quyền hệ thống trên Android 13+.

