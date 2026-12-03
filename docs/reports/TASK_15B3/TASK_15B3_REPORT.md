# TASK 15B.3 – SoundCloud Playlist

Ngày 02/12/2026. Baseline TASK 15B.2. Đã đọc báo cáo TASK 10, 15, 15A, 15B1 và 15B2, đối chiếu Playlist, Favorites, queue, Room và hai build profile hiện tại. Thiết bị kiểm thử là Pixel_4 API 37, serial `emulator-5554`.

## Thiết kế

Playlist và Favorites dùng chung mapper cho metadata local và SoundCloud trong `local_tracks`. Bài online dùng `SOUNDCLOUD:<permalink>`. File local dùng khóa URI hiện có. Playlist giữ `entryId` và vị trí độc lập với TrackKey, loại bản lặp theo đúng TrackKey. Reorder, đổi tên và xóa tiếp tục đi qua giao dịch Room v3. Metadata SoundCloud được dọn khi mất liên kết cuối cùng, với điều kiện Favorite, Playlist và các bảng liên quan đều đã hết tham chiếu.

Search có mục Thêm vào playlist trong menu của từng bài. Favorites cung cấp thao tác trong menu hàng. Full Player dùng cùng hộp chọn playlist với metadata track đang phát. Playlist hiển thị ảnh, tên, artist, thời lượng nếu biết và nhãn nguồn.

Play All và Shuffle của Playlist/Favorites dùng cùng đường dựng native queue. Với mỗi bài SoundCloud, ứng dụng đọc bản tải theo đúng permalink và kiểm tra file hợp lệ, rồi mới chọn stream khi có mạng và profile hỗ trợ. Native queue dùng ExoPlayer và MediaSession hiện có. Standard giữ Widget cho lượt phát online từng bài và chỉ đưa các mục native vào queue hàng loạt. Resolver stream/download giữ nguyên.

## Bàn giao

Demo và Standard build đạt. Mỗi profile có 85/85 unit test, lint 0 lỗi và 11 cảnh báo. Instrumentation Demo đạt 10/10. Standard đạt 4/5 ở lượt chung và 1/1 khi chạy lại ca legacy bị hết thời gian chờ window focus. Trên Pixel_4, Demo tự chuyển từ WAV local sang Sentinel khi màn hình tắt. Standard phát Hiraeth từ Playlist Play All khi cả Wi-Fi lẫn dữ liệu di động đều tắt. Room giữ schema v3 và mọi khóa cũ. Demo đã cài lại, mở app và đối chiếu SHA-256. [Room](logs/room-verification.json) · [APK bàn giao](logs/handoff.json)

[Kết quả kiểm thử](TEST_RESULTS.md) · [Các file thay đổi](CHANGELOG.md) · [Giới hạn](KNOWN_LIMITATIONS.md) · [Việc người dùng cần làm](USER_ACTION_REQUIRED.md)
