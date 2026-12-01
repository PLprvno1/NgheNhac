# Kiến trúc Audio Resolver

```text
Discovery → lựa chọn Content ID → lấy metadata qua transport được cấp quyền
  → AudioResolver / AudioStreamSelector → AudioStreamDescriptor
  → QueueMedia / NativePlayback → AudioPlaybackService → Media3
```

- **A trong phép thử.** `Downloader` tạm chỉ đọc GET HTTPS của hai endpoint public CCC. `StreamInfo.getInfo(ServiceList.MediaCCC, ...)` trả stream thật. Dùng lại `NewPipeAudioResolver` và `AudioStreamSelector` của TASK 04D với allowlist URI riêng cho asset thử. API quảng bá OPUS và MP3. Adapter chọn MP3 theo danh sách tương thích hiện tại. `getCodec` và bitrate danh định trống trong descriptor NewPipe. Không suy diễn codec từ MIME khi ghi kết quả.
- **B trong phép thử.** Tiến trình PC chỉ bật extractor CCC, một mục, format MP3 audio-only và `download=False`. Kiểm tra MIME và Range trên CDN bằng yêu cầu riêng có giới hạn. Khi đưa vào app, adapter Python chỉ nên cung cấp Content ID, URI, MIME/container, codec, duration, bitrate, delivery, expiry và seekability nếu nguồn cung cấp. Không truyền JSON thô từ extractor.
- **Khi có đường YouTube được phép.** Tái sử dụng một ExoPlayer và một MediaSession. Resolve trên worker cho bài vừa chọn. Gắn kết quả với UUID của queue entry và số thứ tự yêu cầu để bỏ kết quả tới muộn, kể cả khi người dùng quay lại cùng bài. Cô lập lỗi từng mục. Giữ URI có thời hạn trong bộ nhớ, kiểm lại ở thời điểm prepare và không ghi vào Room/Snapshot. Session hiện nhận local và các fixture đã duyệt, vì vậy cần thêm chính sách chấp nhận descriptor theo nguồn đã được xác minh trước khi nối live.
- **Tiêu chí bàn giao.** Media3 phải READY, chọn audio track, không chọn video track và vị trí tăng. Sau đó mới mở rộng Full Player, Mini Player, Queue và Background nếu quyền nguồn cho phép. Fallback xem video tiếp tục đi IFrame.
