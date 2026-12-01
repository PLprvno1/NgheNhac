# Kiến trúc PoC và luồng phát

```text
Streaming PoC (src/debug)
  A: hai URL HTTPS đã duyệt
  B: MediaWiki Search + Imageinfo → khớp URL đã duyệt
  Smoke test: audio tự tạo qua HTTP loopback của emulator
                ↓
NativePlayback → MediaController → AudioPlaybackService → ExoPlayer
                ↓                          ↓
   Full Player / Mini Player        MediaSession / Notification
```

- `WikimediaAudioProvider` nằm trong source set debug. A trả hai MediaItem có title/credit. B truy vấn namespace File của Commons qua HTTPS, kiểm tra MIME và URL trong danh sách hai bản thu, rồi tạo MediaItem khi có metadata thật. Chuỗi tham số theo dõi của CDN bị bỏ, URL còn lại so khớp chính xác. Search có timeout và chạy trên worker. A và B dùng artwork mặc định trong player. [Search](https://www.mediawiki.org/wiki/API:Search) · [Imageinfo](https://www.mediawiki.org/wiki/API:Imageinfo)
- `NativePlayback.playItems` tái sử dụng kết nối, chờ `READY`, set timeline, prepare và play. Service chỉ nhận queue fixture qua controller của app trong debug. Allowlist có hai URL HTTPS Commons và hai đường dẫn HTTP loopback. Network security config debug chỉ mở cleartext cho `127.0.0.1`. Mỗi mục có UUID. Timeline và các lệnh điều khiển dùng chung với QueueState/QueueEdit. Local Add/Play Next chỉ hoạt động với queue local và người dùng có thể bắt đầu queue local từ thư viện như bình thường. Notification và wake mode mạng đi qua service hiện tại. [Media3 background](https://developer.android.com/media/media3/session/background-playback)
- Khi đổi từ local sang PoC, service chụp queue local trước khi đổi. Các lần chụp sau bỏ qua phiên PoC, kể cả lúc service bị hủy. Local history chỉ ghi content URI. Audio PoC không gán TrackKey local, không đi vào Room và sau khi restart chỉ khôi phục snapshot local. Chọn một bài local từ thư viện kết thúc phiên PoC và cập nhật lại snapshot local. Video đang hoạt động chặn lệnh native, còn mở IFrame tạm dừng native qua cơ chế TASK 04.
- Progressive MP3 dùng ExoPlayer mặc định và buffering của Media3. Seek lấy từ trạng thái Media3 và HTTP Range. M4A/AAC progressive và Opus/WebM là lựa chọn nếu container và decoder được hỗ trợ trên máy đích. HLS và DASH cần thêm module Media3 tương ứng cùng stream hợp lệ, MIME hoặc manifest rõ ràng. HLS/DASH và codec bổ sung thuộc kiểm thử sau. [Định dạng Media3](https://developer.android.com/media/media3/exoplayer/supported-formats)

## Mở rộng sau PoC

| Nguồn | Đích phát và capability |
|---|---|
| LOCAL | NATIVE, Media3, queue, seek theo nguồn, nền, notification, offline theo quyền URI. Equalizer/Visualizer còn phụ thuộc audio session/thiết bị. |
| YOUTUBE, giữ enum hiện tại | EMBEDDED hoặc EXTERNAL, IFrame foreground hiển thị, phiên video và next/previous. |
| ONLINE_AUDIO, đề xuất | NATIVE thông qua URL hợp lệ hoặc đích SDK riêng theo hợp đồng. Mỗi kết quả có cờ full/preview, audio-only, nền, seek runtime, queue, artwork và quyền phù hợp. |

`AudioStreamingProvider` có thể tìm metadata rồi resolve theo cặp `providerId + trackId`. Resolver trả descriptor có URI và MIME, thời hạn hoặc lý do thất bại. Hạn chế việc resolve ngay lúc tìm kiếm. URL thời hạn ngắn nên resolve gần lúc phát hoặc load với cơ chế phù hợp (ví dụ `ResolvingDataSource` cho resolve đủ nhanh, hoặc tầng bất đồng bộ trước khi nạp). Cache theo định danh và phiên xác thực trong bộ nhớ, làm mới có giới hạn khi hết hạn/401/403. Phân biệt mất mạng, region/paywall, nguồn mất, quota, codec và stream không seek. Retry có backoff, phân loại quyền với mất mạng và dùng giới hạn retry.

QueueEntry UUID là danh tính cho từng lần xuất hiện, TrackKey là danh tính bài ổn định theo namespace nguồn. Reuse QueueState, QueueEdit, PlaybackState và MediaController. Snapshot mới nên giữ ID nguồn, ID nội dung, UUID, thứ tự/shuffle, vị trí và repeat, rồi resolve lại URL khi cần phát. Không lưu token hoặc URL ký, kiểm tra quyền lại khi xác thực thay đổi, cho bỏ qua item lỗi và giữ queue/vị trí hợp lệ. Tách artwork HTTPS được phép khỏi content URI dùng để đọc embedded artwork. [Kế hoạch](MIGRATION_PLAN.md)
