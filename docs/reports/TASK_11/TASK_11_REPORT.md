# TASK 11 — Capability Audit & Product Roadmap

Ngày khảo sát: 01/12/2026 (Asia/Bangkok). Mốc code và kiểm thử: TASK 10; emulator Pixel_4 API 37, package `com.example.nghenhac`. Đây là audit code + smoke test, không sửa production.

## Kết luận
Ứng dụng đã có nền tảng rộng: tìm YouTube và SoundCloud, IFrame/Widget playback, thư viện Room, playback Media3, tải/chuyển đổi thử nghiệm, lyrics thủ công, audio tools và personalization cục bộ. Nhưng sự hiện diện của màn hình không đồng nghĩa mọi luồng đã được nghiệm thu đầy đủ. TASK 10 còn 10 PARTIAL và 1 NOT_TESTED; các task trước ghi nhận giới hạn tải trực tiếp từ nền tảng, và phép tải không chứng minh quyền tải mọi nội dung.

Thiếu giá trị nhất hiện nay là một vòng đời người dùng liền mạch: tìm → nghe → lưu vào playlist/favorite → tải khi nguồn thực sự cho phép → offline → trạng thái nhất quán. Cần ưu tiên sửa các đường dẫn chưa hoàn thiện, phân định rõ tính năng chỉ khả dụng ở debug, và kiểm thử UI bằng dữ liệu kiểm soát trước khi mở thêm scope.

## Kiểm chứng
Emulator đã mở MainActivity; ảnh thật ở screenshots/emulator-home.png, logcat ở logs/emulator-smoke-logcat.txt. TASK 10 có 24 PASS / 10 PARTIAL / 1 NOT_TESTED, 66/66 unit test mỗi profile, lint 0 lỗi/5 cảnh báo, và các kiểm thử playback cụ thể — xem [TEST_RESULTS](../TASK_10/TEST_RESULTS.md). Một video YouTube phát tăng thời gian; một video khác không tăng, nguyên nhân chưa kết luận. Không coi lần smoke mở Home là nghiệm thu mọi nút/tính năng.

## Ba task kế tiếp đề xuất
1. TASK 12 — User-flow completion audit/fixes: hoàn tất các thao tác Home/Search/Library/Playlist/Offline, trạng thái rỗng/lỗi/loading, kiểm chứng từng luồng bằng emulator.
2. TASK 13 — Playback/download capability boundaries: tách rõ online play, tải trực tiếp được cho phép, tải thất bại/không hỗ trợ; reconcile Download Manager ↔ MediaStore ↔ Room, regression cho nguồn và local playback.
3. TASK 14 — Search and library relevance: tối ưu cache/phân trang, metadata/artwork và playlist bằng API hiện có; hiển thị nguồn và thời điểm dữ liệu, không thêm nguồn không chính thức.

Chi tiết API, feature matrix, cơ hội, ưu tiên và giới hạn ở các tài liệu kèm theo. Automatic Lyrics tạm hoãn.
