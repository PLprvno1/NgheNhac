# Kết quả kiểm thử

Pixel_4 API 37, serial `emulator-5554`. Cập nhật APK bằng `adb install -r`. Baseline Demo tại đầu lượt build được. Không tạo AVD, gỡ cài đặt hay xóa dữ liệu ứng dụng.

| Ca | Loại | Kết quả | Bằng chứng |
|---|---|---|---|
| Build, unit test và lint Demo | Build trên laptop | PASS | 85/85 unit test, lint 0 lỗi và 11 cảnh báo. [Build Demo](logs/demo-build.log) |
| Build, unit test và lint Standard | Build trên laptop | PASS | 85/85 unit test, lint 0 lỗi và 11 cảnh báo. [Build Standard](logs/standard-build.log) |
| Định danh SoundCloud, bản thu khác permalink và file local riêng | Có kiểm soát | PASS | Ca tham chiếu và file tải giả chạy trong nhóm Demo 9/9. [Instrumentation Demo](logs/demo-instrumentation-final.log) |
| Fallback title/artist và bảo toàn trường đã có | Có kiểm soát | PASS | Hai ca provenance, kiểm tra ID mâu thuẫn và cùng mediaId sau cập nhật. [Instrumentation Demo](logs/demo-instrumentation-final.log) |
| Giữ đúng metadata khi đổi bài nhanh, đổi owner và seek | Live | PASS | Hiraeth → Sentinel, đổi sang embedded owner, phát native và seek. [Instrumentation Demo](logs/demo-instrumentation-final.log) |
| Snapshot SoundCloud | Có kiểm soát | PASS | Restore mediaId, provenance, TrackKey, artwork và vị trí. Kiểm tra signed URL không có trong snapshot. [Instrumentation Demo](logs/demo-instrumentation-final.log) |
| Tải MP3 từ nguồn chính thức nghệ sĩ | Live | PASS | Kiểm tra checksum gốc, duration, format, cover cục bộ và attribution. [Instrumentation tải](logs/demo-live-download.log) |
| Local-first và metadata notification | Live, sau đó tắt mạng | PASS | Search Hiraeth mở file local khi mất mạng. Snapshot có URI content, permalink nguồn và artwork. Notification có title, artist và ảnh bitmap. [Local-first](logs/local-first-final.log) · [Notification](logs/notification-metadata.log) |
| Search → Full Player → Mini Player → Queue | Live Demo | PASS | Các màn hình hiển thị Sentinel (CC-BY). Full Player hiện Scott Buckley và 03:23. [Log UI](logs/stream-ui-verified.log) · [Search](screenshots/verified-search.png) · [Full](screenshots/verified-full-player.png) · [Mini](screenshots/verified-mini-player.png) · [Queue](screenshots/verified-queue.png) |
| Phát nền và notification online | Live Demo | PASS | Khi kịch bản tắt màn hình, MediaSession tiếp tục PLAYING, vị trí tăng 2.981 → 7.167 ms. Notification MediaStyle có Sentinel, Scott Buckley và bitmap. [Log UI](logs/stream-ui-verified.log) · [Notification online](logs/notification-stream.log) |
| Khôi phục khi mở lại app | Live Demo | PASS | Sau force-stop và mở lại, Mini Player hiện đúng Sentinel. [Log UI](logs/stream-ui-verified.log) · [Ảnh sau khi mở lại](screenshots/verified-restore.png) |
| Instrumentation Standard | Có kiểm soát | PASS | 3/3 về định danh file tải, catalog và hủy truy vấn khi đổi nguồn. [Instrumentation Standard](logs/standard-instrumentation-final.log) |
| Bảo toàn Room | Đối chiếu trên emulator | PASS | v3, integrity `ok`, mọi khóa và nội dung dòng cũ giữ nguyên. Tăng một bản tải Hiraeth và các dòng local/history/event phát sinh từ ca kiểm thử. [Đối chiếu](logs/room-verification.json) |

Hai lượt đầu của kịch bản ADB UI dừng vì `uiautomator` không nhận trạng thái idle khi player đang phát hoặc Activity cũ vẫn ở trên Search. Đây là lỗi thao tác của kịch bản kiểm thử. Lượt sau lấy trạng thái phát từ MediaSession và chỉ đọc cây UI lúc đã tạm dừng. [Lượt UI đầu](logs/live-ui-final.log) · [Lượt UI thứ hai](logs/stream-ui-recheck.log)

Migration Room là NOT_TESTED vì task không thay schema. Full legacy suite và các ca tải phá hỏng file, giả lập lỗi mạng hoặc xóa file của TASK 15A không được chạy lại trong lượt này. Ca liên quan đã chạy bằng bản tải Hiraeth mới.
