# Kết quả kiểm thử TASK 15B.2

Pixel_4 API 37 được giữ nguyên. Các profile được thay bằng `adb install -r`.

| Ca kiểm thử | Loại | Kết quả | Bằng chứng |
|---|---|---|---|
| Demo và Standard build, unit, lint | Build trên laptop | PASS | 85/85 unit test mỗi profile, lint 0 lỗi và 11 cảnh báo. [Demo](logs/demo-build.log) · [Standard](logs/standard-build.log) |
| Thêm tim trong Search, mở qua Thư viện và phát từ Yêu thích | Live Demo | PASS | Sentinel phát native, MediaSession hiện đúng bài. [Log UI](logs/demo-ui.log) · [Search](screenshots/01-search-favorite.png) · [Favorites](screenshots/02-library-favorites.png) |
| Đồng bộ trạng thái và thêm/bỏ tim trong Full và Mini Player | Live Demo | PASS | Cả hai nút đổi từ bỏ tim về thêm tim rồi về đã lưu. [Full](screenshots/03-full-player.png) · [Mini](screenshots/04-mini-player.png) |
| Giữ Favorite sau khi đóng/mở app | Live Demo | PASS | Khởi động lại tiến trình và mở Yêu thích vẫn thấy Sentinel. [Ảnh](screenshots/05-favorite-restored.png) |
| Local-first qua Yêu thích | Live Search, sau đó tắt mạng | PASS | Hiraeth phát file hiện có, snapshot xác nhận URI content cùng `downloadOrigin` đúng permalink. Không tải lại file. [Log UI](logs/demo-ui.log) · [Ảnh local-first](screenshots/06-local-first-offline.png) |
| Chuẩn hóa/dedup, phân biệt bản thu, đóng/mở DB và bỏ tim | Fixture Room riêng | PASS | TrackKey khác nguồn giữ riêng dù metadata trùng, alias dùng một hàng, URI ký bị loại. Fixture DB riêng được xóa sau test. [Instrumentation Demo](logs/demo-instrumentation.log) |
| Hồi quy TASK 15B.1 và native stream | Fixture + live Demo | PASS | 8/8 gồm identity, snapshot, phát live, seek và đổi bài nhanh. [Instrumentation Demo](logs/demo-instrumentation.log) |
| Hồi quy Favorites local | Instrumentation Standard | PASS | Bộ 3/3 gồm fixture Room, khóa file tải, luồng tìm local → yêu thích → phát. [Instrumentation Standard](logs/standard-instrumentation.log) · [Ảnh phát local](screenshots/standard-local-regression.png) |
| Hồi quy YouTube | Live Standard và Demo | PASS | Standard trả 10 kết quả và còn nút Lưu liên kết vào NgheNhac. Demo đã lưu, mở lại thấy nút Bỏ lưu liên kết, rồi xóa và xác nhận trạng thái Lưu trở lại. [Cây UI Standard](logs/standard-youtube-verified.json) · [Log Demo](logs/demo-youtube-roundtrip.log) · [Ảnh bỏ lưu](screenshots/09-youtube-remove-link.png) |
| Room và dọn fixture | Đối chiếu trước/sau | PASS | Sentinel và Hiraeth đã bỏ Favorite. Không còn hàng fixture trong favorites/local_tracks. Mọi khóa cũ được bảo toàn. Hồi quy phát local tạo bốn listening event và cập nhật ba dòng nghe gần đây. [Room](logs/room-verification.json) |
| Bàn giao Demo | Cài lại và mở app | PASS | SHA-256 APK đã cài khớp bản Demo. Wi-Fi và dữ liệu di động được khôi phục. [Handoff](logs/handoff.json) · [Ảnh](screenshots/08-demo-handoff.png) |
| Offline khi không có bản tải, bài bị khóa và mở Widget | Kiểm tra theo phạm vi | NOT_TESTED | Các nhánh dùng kiểm tra mạng tại routing và trạng thái lỗi hiện có của Native/Widget. Ca local-first offline có bằng chứng riêng. |

Hai lỗi compile trong lượt đầu là thiếu tham chiếu `Toast` và test cố dùng `MusicDatabase` như `AutoCloseable`. Đã sửa và chạy lại. [Compile ứng dụng lần đầu](logs/demo-compile-first.log) · [Compile test lần đầu](logs/demo-compile-test.log)

Matcher chạy trên Standard dùng nhãn YouTube ngắn nên hết thời gian chờ. Cây UI gốc xác nhận nhãn đầy đủ và lượt Demo chạy trọn luồng dùng nhãn đó. [Log matcher](logs/standard-youtube.log)
