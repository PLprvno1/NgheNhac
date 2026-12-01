# Kiểm thử TASK 05B

Pixel_4 API 37, bản debug cài cập nhật qua ADB. Hai bài kiểm thử dùng MP3 tone tổng hợp gắn ảnh bìa hình học tự tạo. LRC và TXT kiểm thử cũng tự tạo. Chỉ ảnh chụp app được đưa vào báo cáo. Âm thanh được xác nhận qua trạng thái âm thanh Android.

| Hạng mục | Trạng thái | Quan sát |
| --- | --- | --- |
| Build debug, unit test, lint | PASS | Gradle thành công, 22/22 unit test, 0 lỗi lint, 12 cảnh báo sẵn có |
| LRC/TXT parser, offset, tìm dòng và cache màu | PASS | Kiểm tra UTF-8 BOM, Việt ngữ, CRLF/LF, ba dạng timestamp, nhiều mốc, trùng mốc, metadata, giới hạn tệp, mốc lỗi, tra tiến/lùi, tách TrackKey, palette và cache giới hạn |
| Local playback | PASS | Android ghi nhận audio phát bài A. Thông tin bài có album Studio 05B, audio/mpeg, 96 kbps và 44.100 Hz từ dữ liệu thực |
| Màu từ hai artwork | PASS | Cùng tọa độ ảnh chụp nền có màu `#432118` ở bài A và `#17284B` ở bài B |
| Tắt màu theo ảnh và fallback | PASS | Cùng bài B khi tắt trở về xanh than `#163328` tại tọa độ trên. Tệp không có artwork dùng placeholder và gradient mặc định khi bật |
| Nhập LRC | PASS | Chọn tệp bằng Android SAF. Hiện mode Đồng bộ từng dòng và đọc đúng tiếng Việt |
| Highlight, Pause và Resume | PASS | Dừng ở 00:10, dòng đang chọn giữ nguyên trong lúc Pause. Resume đến 00:16 chuyển sang dòng kế tiếp |
| Seek tới/lùi bằng lời | PASS | Chạm câu ở 18 giây có offset file +100 ms, màn hiển thị 00:17 vì làm tròn xuống. Chạm dòng trước quay về 00:05 và highlight đúng |
| Cuộn tay và theo lại | PASS | Swipe làm hiện nút Về dòng đang phát. Chạm nút ẩn nó và đưa về dòng hiện tại |
| Offset riêng và thay bài | PASS | Chỉnh muộn +0,5 giây trên A. Next sang B hiện trạng thái chưa có lời. Previous về A hiển thị bản đúng cùng offset |
| TXT | PASS | Nhập qua trình chọn Android. TXT có chế độ Không đồng bộ, giữ dấu tiếng Việt và dòng trống |
| Khởi động lại và snapshot | PASS | Force Stop rồi mở lại. Mini Player khôi phục bài B, TXT còn đọc được. A vẫn giữ LRC và +0,5 giây |
| Mini Player và Full Player | PASS | Cùng nhận bài B với artwork xanh, tên bài và trạng thái từ Media3. Cả hai mở trong luồng Thư viện |
| Tối và Sáng | PASS | Bản tối đổi nền theo ảnh, tắt được trong Cài đặt. Bản sáng có nền nhẹ và đọc được TXT. Chế độ đã trả về Tối |
| Dán, thay và xóa bản lời | PASS | Lưu văn bản thử, thay bằng văn bản mới và xác nhận xóa. Màn Lyrics trở về trạng thái chưa có lời |
| Room | PASS | Phiên bản vẫn là 1 sau cài đè và khởi động lại, bài cục bộ từ trước vẫn hiện diện |
| SoundCloud tìm kiếm và phát | PASS | Tavily trả 15 kết quả native. Widget sẵn sàng, vị trí tăng tới 3.639 ms và Android ghi nhận audio |
| YouTube tìm kiếm và phát | PASS | Search HTTP 200, 10 kết quả. Chọn Faded, IFrame chính thức chuyển từ ready sang playing và Android ghi nhận audio |
| Lyrics trực tuyến | BLOCKED | Hai truy vấn metadata LRCLIB có kết quả Việt Nam. Phạm vi quyền lời và độ khớp theo phiên bản cần được xác minh |
| Lyrics SoundCloud/YouTube | NOT_SUPPORTED | Giữ player nhúng và phạm vi foreground |
| Các biến thể ngoài smoke | NOT_TESTED | Playback trên loa vật lý, xoay màn hình, lặp và tự chuyển cuối bài khi Lyrics đang mở |

### Ảnh Pixel_4

[Full Player A](screenshots/01-full-warm.png) · [Full Player B](screenshots/02-full-cool.png) · [Mini Player](screenshots/03-mini.png) · [Lyrics đồng bộ](screenshots/04-lyrics-sync.png) · [Lyrics sau seek](screenshots/05-lyrics-seek.png) · [Offset](screenshots/06-offset.png) · [Nhập lời](screenshots/07-import.png) · [TXT](screenshots/08-plain.png) · [Cài đặt](screenshots/09-dynamic-setting.png) · [Fallback](screenshots/10-fallback.png)

[Log Gradle](logs/gradle-summary.log) · [Log smoke đã lọc](logs/pixel4-smoke.log) · [Khảo sát metadata](logs/lrclib-metadata.log)
