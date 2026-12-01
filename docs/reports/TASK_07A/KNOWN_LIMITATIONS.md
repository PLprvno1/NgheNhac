# Giới hạn

- **BLOCKED** · Tải trực tiếp từ IFrame YouTube và SoundCloud Widget. Hàng hành động hoạt động với mapping bản MP3 độc lập đã duyệt cho đúng track/video.
- **PARTIAL** · Tải MP3 có sẵn đã kiểm chứng. Chuyển WAV/M4A/OGG sang MP3 cần encoder Android đã kiểm chứng. Bản này phản hồi lỗi với file sai codec.
- **NOT_SUPPORTED** · Pause/Resume theo Range, tải hàng loạt playlist, URL có query hoặc thông tin xác thực. Retry bắt đầu lại. URL người dùng nhập chỉ tồn tại trong phiên, cần nhập lại sau khi mở app nếu muốn retry file tự nhập.
- **NOT_TESTED** · Thiết bị thật, arm64-v8a, Android 7–9, thẻ nhớ vật lý và nhu cầu của thiết bị khi ngủ sâu dài hạn.
- Tác vụ tải nền tuân theo giới hạn foreground service dataSync. Sau Force Stop, tác vụ dở được đối chiếu và có thể yêu cầu retry. Nếu network read chưa trả dữ liệu, hủy đợi đến lúc đọc tiếp hoặc timeout.
- Đã kiểm chứng phục hồi download dở bằng fixture journal và tệp tạm trên Android. Phép thử Force Stop đúng lúc truyền HTTPS chưa tái lập ổn định.
- Hộp xác nhận xóa MediaStore ngoài quyền sở hữu dùng Android 11+. File chỉ cấp quyền đọc bằng SAF không có thao tác xóa vật lý từ ứng dụng.

