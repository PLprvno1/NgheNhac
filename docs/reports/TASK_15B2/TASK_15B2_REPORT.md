# TASK 15B.2 – SoundCloud Favorites

Ngày 02/12/2026. Baseline TASK 15B.1 trong workspace `D:\Android\NgheNhac`. Đã đối chiếu báo cáo TASK 10, 15, 15A và 15B1. Thiết bị kiểm thử là Pixel_4 API 37, serial `emulator-5554`.

## Thiết kế

Search, Full Player, Mini Player và danh sách Yêu thích quan sát cùng LiveData Room qua `LibraryViewModel`. Search hiển thị nút tim riêng bên cạnh Lưu liên kết và Tải xuống. Nút tim Mini Player xuất hiện khi đang hiển thị mục SoundCloud native. Thao tác thêm/xóa dùng trạng thái đích và ghi tuần tự trên `libraryWorker`.

Repository xác thực permalink và lưu `SOUNDCLOUD:<permalink>` cùng title, artist, artwork CDN SoundCloud công khai và duration nếu có. `favorites.trackKey` là khóa chính, cùng giao dịch với metadata trong `local_tracks`. Khi bỏ tim, metadata SoundCloud chỉ được dọn nếu không còn tham chiếu từ các bảng khác. Room giữ schema v3 và các khóa hiện có.

Mục SoundCloud trong Favorites chạy qua `SoundCloudDiscoveryActivity`, kiểm tra file tải hợp lệ theo cùng permalink trước khi stream. Favorite online vẫn dùng khóa SoundCloud dù phiên phát dùng bản tải. Nút tim trên file tải dùng khóa LOCAL của file. Bản cục bộ độc lập và bản đăng lại có khóa riêng. Khi thiếu mạng và thiếu file local, giao diện báo lỗi kết nối. Standard có đường Widget hiện có cho bài online.

## Bàn giao

Demo và Standard build đạt, mỗi profile 85/85 unit test và lint 0 lỗi, 11 cảnh báo. Instrumentation đạt 8/8 trên Demo và 3/3 trên Standard. Demo đã cài lại và mở thành công trên Pixel_4, SHA-256 trùng APK bàn giao. Room v3 kiểm tra toàn vẹn đạt, mọi khóa cũ còn đủ. Các Favorite kiểm thử đã được dọn. [Handoff](logs/handoff.json) · [Đối chiếu Room](logs/room-verification.json)

[Kết quả kiểm thử](TEST_RESULTS.md) · [Các file thay đổi](CHANGELOG.md) · [Giới hạn](KNOWN_LIMITATIONS.md) · [Việc người dùng cần làm](USER_ACTION_REQUIRED.md)
