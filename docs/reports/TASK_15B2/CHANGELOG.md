# Các thay đổi TASK 15B.2

- `LibraryDao`, `MusicRepository`, `LibraryViewModel`: giao dịch Favorites theo khóa chuẩn hóa, chuyển đổi hàng Room theo nguồn, xử lý lỗi ghi và lọc metadata online ra khỏi truy vấn dành cho nhạc thiết bị.
- `SoundCloudIdentity`, `QueueMedia`, `SoundCloudDiscoveryActivity`: xây đối tượng Favorite chuẩn hóa, chia sẻ metadata từ native player và báo mất mạng sau khi kiểm tra local-first.
- `SearchFragment`, `OnlineCards`, `row_online_result.xml`: nút tim cho từng bài SoundCloud và cập nhật theo quan sát Room.
- `AudioPlayerActivity`, `MainActivity`, hai layout `activity_main.xml` và `Ui`: đồng bộ nút tim Full/Mini Player, dùng icon và nhãn truy cập hiện có.
- `FavoritesFragment`, `TrackAdapter`: hiển thị nguồn, chọn phát riêng theo routing và bỏ tim ngay trên hàng.
- `Task15B2FavoritesTest`: fixture Room riêng cho chuẩn hóa, dedup, đóng/mở, bảo toàn track trùng tên và kiểm tra URL nguồn được ghi. Fixture được dọn ngay trong test.
