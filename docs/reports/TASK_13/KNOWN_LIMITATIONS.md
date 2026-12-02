# Known limitations
02/12/2026.
- SoundCloud Direct Download vẫn BLOCKED; không có phép tải original được cấp quyền mới trong task này. Kết quả HTTPS CC0 không chứng minh SoundCloud/YouTube live download.
- YouTube Direct live không thử tải mới ở TASK13; giữ cấu hình/phương thức của09C, kiểm local-first và validator/nonce/deadline mới.
- Kiểm published là structural MP3 validation, không full-file hash/decode mọi frame; bit corruption sâu có thể chỉ được player phát hiện.
- URI có thể đổi sau validation; hệ thống reconcile khi startup/resume/observer/resolve. Không hứa atomic consistency giữa MediaStore và Room.
- SAF revoke/regrant thật, move file sang URI hoàn toàn mới, Android OEM/điện thoại thật chưa được kiểm chứng. Missing/corrupt URI dùng fixture riêng.
- Process death kiểm DOWNLOADING bằng fault-injected transport với stage thật; không nói rằng đã kill ở mọi thời điểm publish/encode. Orphan pending MediaStore không xác định chủ được giữ, không xóa bừa.
- Không HTTP Range resume, không tự retry vô hạn; retry tải lại từ đầu.
- ENOSPC/timeout/conversion lỗi được fault injection; không làm đầy đĩa hoặc stress mạng. Không kiểm xóa file người dùng.
- Không quét/ghép nhạc theo tên hay acoustic fingerprint. Nội dung trùng khác source vẫn chỉ dedup byte-identical trong output do engine quản lý.
- Lượt tải đầu FAIL assertion dùng UI projection đã disconnect; giữ log, không báo toàn lượt PASS. Lượt thứ hai dùng nguồn CC0 mới và MediaSession hệ thống.
- Metadata live có title từ filename; không có artist/album/artwork trong file thử thì giữ thiếu. Test metadata/artwork riêng dùng fixture mới có tag rõ ràng.
