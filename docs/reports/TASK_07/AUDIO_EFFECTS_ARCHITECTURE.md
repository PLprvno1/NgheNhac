# Kiến trúc hiệu ứng âm thanh

AudioPlaybackService sở hữu ExoPlayer, MediaSession và LocalAudioTools. NativePlayback báo quyền sở hữu nguồn cho service. LocalAudioTools chỉ nối SessionEqualizer với audio session lớn hơn 0 khi MediaItem có TrackKey nhạc thiết bị. Khi session đổi hoặc nguồn nhúng tiếp quản, effect cũ được giải phóng. PlaybackTools chuyển lệnh và trạng thái giữa service và Activity.

SessionEqualizer đọc quyền điều khiển, trạng thái bật, số band, tần số trung tâm, gain đã áp dụng, giới hạn cùng tên preset Android. Thiết bị có thể từ chối khởi tạo hoặc để ứng dụng khác nắm quyền điều khiển. UI có trạng thái tương ứng và playback tiếp tục. Android dùng milliHz và milliBel. UI chia cho 1000 và 100 để hiển thị Hz và dB.

Pixel_4 báo hỗ trợ Equalizer với 5 dải và dải gain −1500 đến +1500 mB. AudioEffect.queryEffects cũng liệt kê BassBoost. TASK 07 triển khai Bass Boost dưới dạng preset Equalizer để tránh cộng dồn gain. Khả năng đặt strength của BassBoost riêng chưa được đo vì tính năng đó không triển khai.

- [Android Equalizer](https://developer.android.com/reference/android/media/audiofx/Equalizer)
- [Android AudioEffect](https://developer.android.com/reference/android/media/audiofx/AudioEffect)
- [Android BassBoost](https://developer.android.com/reference/android/media/audiofx/BassBoost)
