# Kết quả kiểm thử TASK 15B.3

Kiểm thử trên Pixel_4 API 37, serial `emulator-5554`. APK cập nhật bằng `adb install -r`. Fixture test dùng playlist và WAV riêng, hoặc đọc bản tải Hiraeth đã có để kiểm tra local-first.

| Ca | Loại | Kết quả | Bằng chứng |
|---|---|---|---|
| Demo và Standard build, unit, lint | Build laptop | PASS | 85/85 unit mỗi profile. Lint 0 lỗi, 11 cảnh báo. [Demo](logs/demo-build.log) · [Standard](logs/standard-build.log) |
| Search, Favorites và Full Player thêm SoundCloud vào playlist | Live Demo | PASS | Ba điểm mở tạo playlist fixture có Sentinel. [Search và Favorites](logs/demo-ui.log) · [Full Player](logs/demo-full-recheck.log) · [Ảnh Search](screenshots/search-add-playlist.png) · [Ảnh Favorites](screenshots/favorites-add-playlist.png) · [Ảnh Full Player](screenshots/full-player-add-playlist.png) |
| Playlist tồn tại sau khi mở lại app | Live Demo | PASS | Buộc dừng tiến trình rồi mở lại từ bộ lọc Playlist trong Thư viện. Sentinel vẫn nằm trong playlist. [Log](logs/demo-ui-reopen-full.log) · [Ảnh](screenshots/playlist-after-reopen.png) |
| Favorites Play All phát SoundCloud | Live Demo | PASS | Nút Play All mở phiên native cho Sentinel. [Log](logs/demo-full-recheck.log) |
| Playlist trộn local/SoundCloud, dedup, đổi tên, reorder, đóng/mở Room | Có kiểm soát | PASS | So khóa và thứ tự sau khi mở lại DB, kiểm ảnh và duration. Bỏ bài khỏi playlist vẫn giữ Favorite. Truy vấn local-only chỉ trả hàng local. [Demo 10/10](logs/demo-instrumentation.log) |
| Play All, Shuffle, Next/Previous và tự chuyển khi tắt màn hình | Live Demo và WAV fixture | PASS | Playlist bắt đầu từ WAV, chuyển sang Sentinel khi PowerManager báo màn hình tắt. Queue có 2 mục. [Playback log](logs/demo-playback.log) · [Ảnh playlist](screenshots/mixed-playlist.png) |
| Preview/unavailable trong mixed queue | Live Demo | PASS | Resolver trả `PREVIEW_ONLY`. Trình phát bỏ mục đó và phát WAV kế tiếp. [Playback log](logs/demo-playback.log) |
| Local-first đúng permalink khi offline | Có kiểm soát Demo và offline thật trên Standard | PASS | Demo xác nhận đúng `downloadOrigin` và hai vị trí queue có mediaId riêng. Standard tắt Wi-Fi/dữ liệu di động, bấm Playlist Play All và phát Hiraeth local. Sentinel chưa tải được loại khỏi queue. [Demo](logs/demo-playback.log) · [Standard](logs/standard-playback.log) |
| Standard chọn bài SoundCloud online riêng lẻ | Có kiểm soát | PASS | Bộ dựng trả đường Widget và không tạo danh sách native khi bài chưa có file tải. [Instrumentation Standard](logs/standard-instrumentation.log) |
| Hồi quy Favorites và identity/native | Có kiểm soát + live Demo | PASS | Favorites dedup, restore snapshot, metadata và đổi nhanh Hiraeth → Sentinel. [Instrumentation](logs/demo-instrumentation.log) |
| Hồi quy playlist local | Instrumentation Standard | PASS sau chạy lại | Lượt chung đạt 4/5. Ca legacy TASK 14 hết thời gian chờ window focus khi tạo playlist. Cùng APK đạt 1/1 khi chạy riêng, không sửa mã legacy. [Lượt chung](logs/standard-instrumentation.log) · [Chạy riêng](logs/standard-local-recheck.log) |
| Room và dọn fixture | Đối chiếu trước/sau | PASS | Schema v3, integrity `ok`. Mọi khóa cũ được giữ. Không còn playlist, mục playlist hoặc Favorite fixture. Việc phát thử cập nhật những dòng nghe gần đây theo cơ chế sẵn có. [Đối chiếu Room](logs/room-verification.json) |
| Cài Demo cuối task | Pixel_4 | PASS | APK đang chạy khớp SHA-256 bản Demo và Activity mở thành công. [Handoff](logs/handoff.json) · [Ảnh bàn giao](screenshots/demo-handoff.png) |
| Từ chối `BLOCKED` riêng và mất mạng giữa một stream | Live | NOT_TESTED | Playback giữ cơ chế báo lỗi và retry hiện có. |

Lượt compile đầu thiếu import `MusicTrack` ở SearchFragment, đã bổ sung và build lại. [Log compile](logs/demo-compile-first.log)

Kịch bản ADB đầu tạo được hai playlist từ Search và Favorites rồi hết thời gian chờ vì playlist cũ hơn nằm ngoài màn hình Thư viện. Lượt kế tiếp dùng bộ lọc Playlist, mở lại thành công và dọn hai fixture. Lượt đó còn vướng thao tác Back trong menu ngữ cảnh, vì vậy ca Full Player chạy riêng bằng đường Search → Favorites → Play All → Mini Player. Các lỗi thao tác được giữ trong log từng lượt.
