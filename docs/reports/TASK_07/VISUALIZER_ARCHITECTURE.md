# Kiến trúc Visualizer

Visualizer ưu tiên Android AudioFX trên đúng audio session Local Media3 lớn hơn 0. Android yêu cầu RECORD_AUDIO. Màn Visualizer giải thích mục đích trước khi người dùng nhấn cấp quyền. Khi từ chối, playback vẫn dùng được. Ứng dụng phân tích luồng của chính nó trong RAM mà không mở microphone, ghi mẫu ra đĩa hay gửi mẫu qua mạng.

Khi AudioFX không cung cấp capture hoặc liên tục trả phổ phẳng trong khi PCM có tín hiệu, service dùng PCM 16-bit đã giải mã từ DefaultAudioSink của cùng ExoPlayer. Processor chuyển nguyên buffer âm thanh cho đường phát. Phân tích trộn kênh, dùng cửa sổ Hann và FFT 1024 mẫu. Bộ đệm tái sử dụng, giới hạn tối đa 25 frame/giây và gộp callback trên main thread. PCM lấy trước hiệu ứng hệ thống, vì vậy số liệu fallback mô tả tín hiệu đầu vào của đường phát.

Canvas vẽ 36 cột nhóm log, 256 điểm waveform hoặc 56 hướng phổ tròn quanh artwork. Biên độ đến từ dữ liệu thật. Ba chế độ dùng cùng MediaSession và cùng vị trí phát. Capture và phân tích dừng khi màn rời foreground, playback dừng, session thay đổi hoặc nguồn nhúng tiếp quản. Pause cho phép đường vẽ giảm dần về mức yên lặng. UI báo không hỗ trợ khi các đường capture đều chưa cung cấp frame.

- [Android Visualizer](https://developer.android.com/reference/android/media/audiofx/Visualizer)
- [Media3 DefaultRenderersFactory](https://developer.android.com/reference/androidx/media3/exoplayer/DefaultRenderersFactory)
- [Media3 DefaultAudioSink](https://developer.android.com/reference/androidx/media3/exoplayer/audio/DefaultAudioSink.Builder)
