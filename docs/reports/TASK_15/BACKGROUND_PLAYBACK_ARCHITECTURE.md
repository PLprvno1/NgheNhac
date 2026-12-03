# Kiến trúc phát nền – TASK 15

## Trước TASK 15

| Nguồn | Engine | Phát nền |
|---|---|---|
| Local/đã tải | ExoPlayer trong `AudioPlaybackService` + `MediaSession` | Có |
| YouTube | IFrame trong `YouTubePlayerActivity` | Không, cần giữ màn hình |
| SoundCloud | Widget trong `SoundCloudPlayerActivity` (debug source set) | Không, cần giữ màn hình |

`AudioPlaybackService.validItems`, `QueueEdit.insert`, `PlaybackSnapshot.write` và `NativePlayback.publish` đều chỉ chấp nhận URI `content://`. Vì vậy SoundCloud không có đường vào player native.

## Sau TASK 15

```mermaid
flowchart LR
  S[Search / link chia sẻ / Saved link / Download Manager] --> D[SoundCloudDiscoveryActivity.openPublicLink]
  D -->|1. local-first| L[Ui.openLocalFirst → file đã tải]
  D -->|2. track đơn, build Demo| N[SoundCloudNativeLauncher<br/>preflight có hủy]
  N -->|resolve OK| P[NativePlayback.playNativeItems]
  N -->|bị từ chối| X[Dialog lý do + Thử lại + Widget foreground do người dùng chọn]
  D -->|3. playlist/set hoặc Standard| W[Widget foreground như cũ]
  P --> C[MediaController] --> A[AudioPlaybackService<br/>1 ExoPlayer + 1 MediaSession]
  A --> F[DefaultMediaSourceFactory + HLS module]
  F --> R[ResolvingDataSource]
  R -->|URI = permalink| SS[SoundCloudStream<br/>cache RAM, timeout 40 s]
  SS --> PY[Chaquopy soundcloud_stream.py<br/>yt-dlp SoundcloudIE, hls_aac]
  R -->|URL HLS ký, chỉ trong RAM| CDN[playback.media-streaming.soundcloud.cloud]
  A --> Snap[PlaybackSnapshot: chỉ lưu permalink]
```

### Danh tính và lưu trữ

- `MediaItem.uri` của bài SoundCloud là permalink công khai, ví dụ `https://soundcloud.com/scottbuckley/hiraeth-cc-by`. Item có `mimeType = application/x-mpegURL` để `DefaultMediaSourceFactory` chọn `HlsMediaSource`.
- URL playlist có chữ ký (`expires`, `Signature`, `Policy`, `Key-Pair-Id`) chỉ được tạo trong `ResolvingDataSource` lúc nạp. URL này nằm trong cache RAM của `SoundCloudStream` và không đi vào MediaItem, Room hay snapshot. Instrumentation `snapshotStoresPermalinksButNoSignedUrl` đã kiểm tra điểm này.
- `QueueMedia.trackKey` vẫn chỉ trả về key cho LOCAL. Favorites, lyrics và lịch sử nghe theo `TrackKey` không bị gắn nhầm bài SoundCloud thành bài cục bộ. `QueueMedia.isNative` bao gồm local và SoundCloud stream, dùng cho điều khiển, queue, snapshot, Sleep Timer và EQ.

### Bất đồng bộ, hủy và chống ghi đè cũ

| Rủi ro | Cơ chế |
|---|---|
| Người dùng chọn bài mới khi bài cũ đang resolve | Launcher hủy preflight cũ (`pending` theo Activity). Callback cũ bị bỏ qua. |
| Queue thay đổi khi loader đang resolve | Việc resolve chạy trên loader thread của chính media period. Media3 hủy và bỏ kết quả của period cũ. Instrumentation `rapidQueueReplacementKeepsNewestSelection` xác nhận bài mới vẫn được giữ. |
| CPython không thể bị ngắt | `Future.get(40 s)` trả `NETWORK_TIMEOUT`. Kết quả trễ chỉ cập nhật cache, không đổi bài. |
| Activity đã đóng khi resolve xong | Kiểm tra `isFinishing/isDestroyed`, chỉ mở Full Player khi Activity ở trạng thái STARTED. |

### Hết hạn, lỗi và phục hồi

- Cache coi URL đã cũ khi còn dưới 15 phút trước `expires` (thời hạn đo được khoảng 2 giờ). Nếu không có `expires`, URL chỉ dùng tối đa 30 phút.
- `StreamLoadPolicy` (`DefaultLoadErrorHandlingPolicy(6)`) không retry khi resolver từ chối vĩnh viễn hoặc CDN trả HTTP 401/403/410. Lỗi mạng tạm thời được retry, mỗi lần chờ tối đa 5 s.
- `recoverStream` trong `onPlayerError`:
  - Luôn xóa URL đã cache.
  - Lỗi vĩnh viễn (BLOCKED, PREVIEW_ONLY, NOT_FOUND…): hiện thông báo. Nếu người dùng đang muốn phát và queue còn bài, chuyển sang bài kế.
  - Lỗi tạm thời (403/expiry, mạng, 429): chỉ xử lý khi `playWhenReady=true`. Gọi lại `prepare()` tại đúng vị trí, tối đa 3 lần cho mỗi item. Thời gian chờ là 0,5 s cho 403, 3/6/9 s cho lỗi mạng và 10 s cho 429. Bộ đếm reset khi bài phát lại thật sự.
  - Hết số lần thử: tạm dừng và báo lỗi. Hệ thống không tự chuyển sang Widget và không tự báo PLAYING.

### Service, wake lock và foreground

- Không thêm service hay permission mới. Manifest đã có `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK` và `INTERNET`. `MediaSessionService` của Media3 tự quản lý notification và trạng thái foreground.
- `updateWakeMode()` đặt `WAKE_MODE_NETWORK` (wake lock và Wi-Fi lock do ExoPlayer giữ khi phát) khi item hiện tại là stream. Item local dùng `WAKE_MODE_LOCAL`. ExoPlayer tự nhả lock khi pause hoặc stop.
- `NativePlayback.playNativeItems` mượn controller tạm khi Activity gọi không giữ client, ví dụ màn hình link SoundCloud. Controller được trả lại sau khi lệnh chạy, hoặc chậm nhất sau 20 s. Lỗi này đã được tái hiện ở lần chạy đầu và đã sửa (xem TEST_RESULTS).

### Ownership

Thiết kế giữ nguyên `PlaybackOwnership` của TASK 10. Khi YouTube IFrame hoặc SoundCloud Widget nhận quyền phát, `enterEmbeddedPlayback` tạm dừng ExoPlayer và chặn lệnh native. Instrumentation `embeddedOwnerPausesNativeStream` đã kiểm tra trường hợp này.
