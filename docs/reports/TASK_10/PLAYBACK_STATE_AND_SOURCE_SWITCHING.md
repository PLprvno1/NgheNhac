# State và chuyển nguồn

## Quyền sở hữu
NativePlayback.state() phản ánh MediaController; queue() phản ánh Timeline/ShuffleOrder. onlineState() là projection readonly của callback foreground engine, không phải state do UI tự giả định Play.

PlaybackOwnership chứa Source NATIVE/YOUTUBE/SOUNDCLOUD/EMBEDDED, object owner và generation. Cùng owner enter idempotent; owner khác tăng generation; leave từ owner cũ bị bỏ. publishOnline cần khớp owner/token/source. Thao tác chọn local chủ động invalidates online owner và gọi stop callback trước khi gửi lệnh native.

## Chuyển trạng thái
```mermaid
stateDiagram-v2
 [*] --> NativePaused
 NativePaused --> NativePlaying: user play
 NativePlaying --> OnlineLoading: enter foreground source / park native
 OnlineLoading --> OnlineReady: engine ready
 OnlineReady --> OnlinePlaying: user / supported engine event
 OnlinePlaying --> OnlinePaused: engine pause
 OnlineLoading --> OnlineError: bounded timeout / engine error
 OnlinePlaying --> NativePaused: online leaves foreground
 OnlinePaused --> NativePaused: close
 OnlineReady --> NativePlaying: explicit local selection
 OnlineError --> OnlineLoading: user retry
```

Park không xóa queue/current position/Shuffle/Repeat. Leave không tự resume native. MediaSession/toggle không được phát native khi online còn giữ quyền. Native notification có thể còn metadata paused của queue được park; không cung cấp online system controls giả.

YouTube: mỗi HTML document có token mới; title từ document trước hoặc video identity không khớp bị loại. Buffering có deadline25s; ready timeout15s. Position/duration trong projection để -1 vì chưa đo qua bridge, không lấy progress UI làm engine time. Source hỗ trợ điều khiển IFrame hiển thị; không background/screen-off/notification.

SoundCloud: Widget instance equality, metadata version và current permalink/index từ getCurrentSound. Đổi bài vô hiệu download identity. Projection dùng position/duration/paused/verified/policy nhận từ Widget. Chưa có tốc độ/Shuffle/Repeat của app hoặc online system control.

Local-first: Ui online entry và SoundCloud openPublicLink lookup direct namespace, resolve kiểm output còn tồn tại. Có file thì mở native offline; không tải/chuyển đổi tự động. Callback mở cũ hoặc Activity không STARTED bị bỏ. YouTubePlayerActivity.open vẫn là entry online thuần để người dùng/chức năng chủ động xem video và phục vụ kiểm thử IFrame.

Đã kiểm controlled owner transitions và live Local→YT→SC→YT→native parked. Chuyển nguồn rapid chỉ vài lượt hữu hạn, không stress. Xem matrix để tránh suy test controlled thành phát live mọi hướng.
