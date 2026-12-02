# File reconciliation
02/12/2026.

## Lỗi và cách sửa
| Lỗi trước sửa (xác định qua source) | Thay đổi | Bằng chứng mới |
|---|---|---|
| File cùng số byte nhưng nội dung hỏng vẫn qua published | MediaExtractor kiểm MPEG audio/sample sau size/URI check | Task13IntegrityTest thay toàn bộ byte fixture bằng zero, giữ nguyên size, rejected |
| missing xóa URI/TrackKey nên mất khả năng nhận lại file | Giữ identity trong journal lỗi; reconcilable query gồm FAILED/missing có URI | Khôi phục byte gốc → Completed lại, completedAt giữ nguyên |
| Không kiểm completed ngay startup | recover gọi reconcile sau interrupted/cleanup | Fixture Completed URI không tồn tại bị chuyển FAILED/missing |
| TrackKey journal sai khiến local-first mở sai target | repairIdentity cho output hợp lệ, ở reconcile và resolve | Fixture TrackKey sai được đưa về LOCAL:URI |
| Cleanup xóa mọi tên .part trong thư mục cache | Chỉ mẫu tên UUID do engine tạo | UUID.encoded.part bị xóa; user-song.part giữ nguyên |
| Record failed không còn nguồn retry tạo dead-end | Bấm hàng lỗi mở dialog retry nếu hỗ trợ hoặc dismiss riêng record | Task13ManagedUiTest xóa row, file fixture vẫn tồn tại |
| Manager play chấp nhận mọi result nonnull | Chỉ mở offline nếu result vẫn Completed | Guard bổ sung cho callback sau reconciliation |

## Bảo toàn dữ liệu
Không DELETE local_tracks, favorites, playlists, playlist_tracks hoặc listening_history trong code reconciliation/dismiss. Giữ title/artist/album và URI của journal missing; source retry vẫn dùng sidecar/canonical identity. Việc xóa bản tải vật lý vẫn cần action xác nhận hiện có; không dùng để test trên dữ liệu thật.

File di chuyển nhưng vẫn giữ URI MediaStore và dùng được không bị đánh lỗi. URI mới hoàn toàn không được ghép tự động bằng tên/artist; người dùng có thể scan/import lại, metadata cũ được giữ. Journal missing từ bản cũ đã mất URI không thể tự suy ra đường dẫn mới; retry theo source nếu hỗ trợ.

## Giới hạn của kiểm tra
Đây là kiểm tra cấu trúc MP3/khả năng đọc, không giải mã và hash toàn bộ mọi file ở mỗi refresh. File có lỗi sâu sau sample đầu có thể cần player báo decode error. File/quyền có thể đổi sau lần kiểm tra; resume/observer/resolve sẽ kiểm lại, không có transaction nguyên tử giữa filesystem và Room. Không xóa pending MediaStore không xác định được chủ sở hữu. URI thiếu trong test là fixture; chưa revoke một SAF grant của người dùng.
