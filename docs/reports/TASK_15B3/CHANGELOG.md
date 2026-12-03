# Các thay đổi TASK 15B.3

- `TrackRows`, `MusicRepository`, `PersonalLibrary`, `LibraryDao`: dùng chung mapper theo TrackKey, lưu permalink công khai, giữ Favorite khi xóa mục playlist và dọn metadata SoundCloud hết tham chiếu.
- `MixedQueue`, `PersonalViewModel`, `DownloadRepository`: dựng queue trên worker, tra bản tải đã xác minh theo TrackKey và giữ routing Widget khi phát riêng trên Standard.
- `NativePlayback`, `QueueMedia`: nhận danh sách MediaItem đã dựng cùng chế độ Shuffle qua cùng native playback pipeline.
- `PlaylistDetailActivity`, `PlaylistDialogs`, `PersonalRows`, `strings_personal.xml`: nhận bài SoundCloud trong dialog, render thông tin theo nguồn, cập nhật ảnh, hiện thông báo phát và tái sử dụng reorder hiện có.
- `SearchFragment`, `OnlineCards`, `row_online_result.xml`: menu Thêm vào playlist và Lưu liên kết. Nút tim và Tải xuống vẫn có trên thẻ bài.
- `FavoritesFragment`, `TrackAdapter`, `NativeTrackMenu`, `AudioPlayerActivity`: thêm vào playlist từ Favorites/Full Player, dùng mixed queue cho Play All/Shuffle của Favorites.
- `Task15B3PlaylistTest`: kiểm tra Room riêng, lựa chọn file local-first, hành vi Standard và queue thật trên emulator.
