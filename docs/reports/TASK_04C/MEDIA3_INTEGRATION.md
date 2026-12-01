# Tích hợp Media3 với fixture đã đăng ký

```text
ID fixture → FixtureAudioResolver → AudioStreamDescriptor
  → MediaItem (MIME, duration, UUID) → NativePlayback → MediaController
  → AudioPlaybackService → ExoPlayer → Full Player, Mini Player, Queue, Notification
```

- Server Python loopback tạo MP3 của TASK 04B và thêm AAC-LC/M4A, Opus/WebM do FFmpeg sinh. M4A đặt metadata đầu tệp. Server trả MIME phù hợp và hỗ trợ HTTP Range. `adb reverse` nối Android với server chỉ lắng nghe trên PC. [Định dạng Media3](https://developer.android.com/media/media3/exoplayer/supported-formats)
- Menu debug chọn danh sách hai fixture. `QueueMedia` đặt MIME, tên, nguồn hiển thị và thời lượng, sinh UUID cho từng mục. Service kiểm tra địa chỉ allowlist và controller của ứng dụng. Player chọn track audio theo định dạng thật, không render video. `sampleMime` từ selected track là bằng chứng thực nghiệm, độc lập MIME khai báo trong descriptor.
- Queue và điều khiển media dùng Timeline và session hiện tại. Remote debug queue chạy trong phiên. Local snapshot giữ theo cơ chế TASK 04B và lịch sử Room chỉ nhận URI local. Mini Player và Full Player dùng artwork mặc định cho tín hiệu tổng hợp. Các mục thử không có artwork từ YouTube.
- IFrame tiếp tục là lối phát video theo thao tác người dùng, không phải fallback tự động từ resolver fixture. Home, Search, OnlineCollectionActivity và các màn hình native hiện tại vẫn có lối sử dụng trước đó.

## Tái hiện

1. Build và cài debug thông thường, mở **Streaming PoC** từ launcher.
2. Chạy `python app/src/debug/tools/serve_audio_fixtures.py` với FFmpeg có AAC và libopus. Chạy `adb -s <serial> reverse tcp:8765 tcp:8765`.
3. Chọn **Thử Audio Resolver · AAC và Opus**, dùng Play/Pause, Next, Previous, Seek và mở Queue từ Full Player. Rời app hoặc tắt màn hình để kiểm tra MediaSession.
4. Để thử mất nguồn, gỡ reverse rồi mở một queue thử mới. Gắn lại reverse và nhấn Phát để thử lại.
