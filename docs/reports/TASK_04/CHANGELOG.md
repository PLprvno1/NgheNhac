# Thay đổi TASK 04

- `AudioPlaybackService` vẫn sở hữu ExoPlayer và MediaSession. Thêm xử lý custom command, khôi phục và lưu snapshot, chính sách sắp xếp khi Shuffle.
- `NativePlayback`, `PlaybackState`, `QueueState`, `QueueMedia`, `QueueEdit` và `PlaybackSnapshot` chia sẻ state và thao tác hàng đợi qua Media3.
- Thêm `QueueActivity`, layout hàng đợi, thẻ mục, tay nắm kéo thả, nút xóa và menu đổi thứ tự. Thêm lối mở ở Full Player và Options Menu.
- Dùng `NativeTrackMenu` trong Library, Favorites, Home và Search cục bộ. Full Player có Shuffle, Repeat và lỗi chi tiết. Mini Player dùng UUID mục để phát hiện chuyển bài và TrackKey/URI cho artwork.
- `YouTubePlayerActivity`, hai layout và `youtube-player.html` giữ phiên IFrame foreground và chuyển mục. Home, Search và OnlineCollection đưa danh sách đã tải vào điểm vào chung.
- Thêm `Task04QueueTest` với tệp WAV tổng hợp ngắn. Bổ sung icon vector và chuỗi tiếng Việt. SharedPreferences snapshot nằm ngoại lệ sao lưu. Dependency, build config và Room schema 1 giữ nguyên.
