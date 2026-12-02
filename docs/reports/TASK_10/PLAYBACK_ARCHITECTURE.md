# Playback architecture – TASK10

## Trước thay đổi
```mermaid
flowchart LR
 UI[Mini / Full / Queue] --> N[NativePlayback / MediaController]
 N --> S[AudioPlaybackService]
 S --> P[1 ExoPlayer + 1 MediaSession]
 Y[YouTube Activity / IFrame] --> E[embeddedOwner trong NativePlayback]
 C[SoundCloud Activity / Widget] --> E
 E -->|pause| S
 P --> W[Snapshot worker]
 P --> L[ListeningTracker / libraryWorker / Room]
```

Mỗi online Activity có callback/lifecycle riêng; cờ embeddedOwner ngăn native commands. Native state vẫn có thể hiện metadata/playing của queue đang được park. YouTube title bridge không có document token. Play Now trên danh sách chứa cùng object nhiều lần chọn lần cuối. Queue move có thể tiếp tục với anchor không tồn tại nếu index=-1.

## Sau thay đổi
```mermaid
flowchart LR
 UI[Mini / Full / Queue] <--> N[NativePlayback / MediaController]
 N <--> O[PlaybackOwnership: owner + generation + source]
 O --> ON[OnlinePlaybackState readonly / capabilities]
 Y[IFrame document token / callbacks] --> ON
 C[Widget instance / callbacks] --> ON
 N --> S[AudioPlaybackService]
 S --> P[ExoPlayer + MediaSession duy nhất]
 P --> Q[Media3 Timeline + UUID / ShuffleOrder]
 P --> W[Snapshot v1 / serial background worker]
 P --> L[ListeningTracker / Room v3]
```

Không thay ExoPlayer/MediaSessionService bằng engine khác. PlaybackOwnership là gate main-thread thuần logic, không player/service. OnlinePlaybackState chỉ chứa quan sát thật/unknown và khả năng foreground; không tạo MediaSession giả cho online.

NativePlayback tiếp tục là facade dùng một MediaController theo số Activity clients. Mỗi close release future/tick, xóa pending commands và công bố trạng thái disconnected không còn chơi. Cancelled future được xử lý an toàn. Khi hết UI clients, service native có thể tiếp tục phát; đóng Activity không release ExoPlayer.

Native state bổ sung engineState/ready/ended từ Media3, mask controls/playing khi online giữ quyền. Mini native ẩn trong online ownership, metadata queue được park để khôi phục. Không ép cả ba engine dùng chung timeline.

Snapshot ghi theo snapshotWorker một luồng, debounce180ms và sampling5s; đọc/kiểm URI ngoài main thread. Service destroyed không nhận restore/event batch trễ. Không thay Room schema hoặc đường native audio focus của Media3.
