# Giới hạn và blocker
- PASS cho đúng video có mapping bản ghi CC0 đã xác minh. Không phải tính năng tải mọi URL YouTube.
- Direct YouTube stream extraction vẫn BLOCKED: TASK này không thêm phương thức truy cập/quyền nền tảng mới, cookie/token/challenge/EJS.
- Python SDK/yt-dlp giữ nguyên và sẵn trong opt-in, nhưng không gọi extractor YouTube vì mapping file độc lập đáp ứng trường hợp đã duyệt. Không dùng thành công CCC để suy ra hỗ trợ YouTube.
- Tải mới cần IFrame xác định đúng current ID; khi chưa ready hoặc mismatch thì không tạo job. File đã có/job đang chạy có local-first shortcut.
- Sheet làm IFrame unload theo foreground policy; generation/lifecycle bảo vệ snapshot lúc confirm, không đọc stream hoặc giữ video chạy ẩn.
- Fresh download được kiểm chứng trong user10 cùng package/APK, dữ liệu Owner không bị reset. Không khẳng định đã tải lại file mới trong Owner vì Owner có bản đã tải cần giữ.
- Test profile/file demo được giữ riêng; hiện đã chuyển về Owner. Máy thật/ARM và nghe loa chưa thử.
- Chỉ có1mapping YouTube trong registry hiện tại. Thêm video cần bằng chứng đúng bản ghi, giấy phép/phương thức tải, locator HTTPS và checksum; không fallback tự động.

Không có blocker còn tái hiện trong case đã duyệt; những video chưa có nguồn phù hợp vẫn không khả dụng.
