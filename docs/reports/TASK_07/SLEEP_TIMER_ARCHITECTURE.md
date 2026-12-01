# Kiến trúc hẹn giờ tắt nhạc

LocalAudioTools do AudioPlaybackService sở hữu. Hẹn theo phút dựa trên mốc SystemClock.elapsedRealtime và tiếp tục khi Pause hoặc chuyển bài cục bộ. Khi đến hạn, gọi pause trên player hiện tại và giữ queue cùng vị trí. Có thể thay thế hoặc hủy ngay khi mở lại sheet. Timer sống trong service và kết thúc khi service bị hủy hoặc Force Stop. Nếu hệ thống đình chỉ tiến trình, service kiểm tra deadline khi được chạy lại.

Chế độ cuối bài giữ UUID của queue entry. Media3 setPauseAtEndOfMediaItems(true) dừng ngay ranh giới tự nhiên, kể cả Repeat One. Service lắng nghe PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM và STATE_ENDED, sau đó trả lại thiết lập pause-at-end cũ. Nhấn Next/Previous hoặc chọn entry khác hủy chế độ cuối bài. Chuyển sang nguồn nhúng hủy cả hai chế độ. Seek vẫn chờ sự kiện thực tế từ Media3.

Timer dùng notification MediaSession hiện có. Fade-out là tùy chọn ngoài phần triển khai để giữ hành vi âm lượng hiện có.

- [Media3 ExoPlayer](https://developer.android.com/reference/androidx/media3/exoplayer/ExoPlayer)
- [Media3 Player](https://developer.android.com/reference/androidx/media3/common/Player)
