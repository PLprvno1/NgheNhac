# Changelog TASK10

## Added
- PlaybackOwnership: source/owner/generation gate thuần logic.
- OnlinePlaybackState: readonly foreground-engine state/capability, unknown time=-1.
- PlaybackOwnershipTest4unit và một ListeningTracker dedup regression unit.
- Task10Snapshot/Native/Online/Features/Restoration/OfflineOnline instrumentation, screenshots/logs/report.

## Changed / Fixed
- NativePlayback: lựa chọn lần identity match đầu của object trùng; explicit local source takeover; native state/control mask khi online; disconnected paused state; cancelled future handling; tick chỉ UI clients/native.
- PlaybackState: engineState/ready/ended từ Media3.
- MainActivity: ẩn Mini native khi embedded active.
- QueueEdit: reject stale missing from/anchor.
- PlaybackSnapshot: isolated test storage constructor, safe artwork, malformed entry/runtime guard, read bound và shuffle order normalization, vẫn v1.
- AudioPlaybackService: destroyed guard cho restore/event batch.
- YouTubePlayerActivity/youtube-player.html: source projection, document token/video identity, buffering timeout; sửa null single-video session trong implementation mới.
- SoundCloudPlayerActivity: source projection/generation trong Widget lifecycle, giữ API/engine cũ.
- Ui/openPublicLink: local-first file existence và token cho callback mở; không auto download.

## Removed
Không xóa feature, dependency, nguồn nhạc hoặc dữ liệu người dùng. Không refactor engine lớn.

Các file resolver Python, downloader/converter, C++ LAME, Room schema và cấu hình version/build profiles giữ nguyên theo baseline. Git ban đầu có nhiều ZIP report bị xóa và docs.rar untracked; không restore/remove các thay đổi ấy. Source comparison trong logs là phạm vi thực của task.

- tools/build-debug.ps1: gi? c?nh b?o native stderr nh?ng quy?t ??nh th?t b?i b?ng Gradle exit code, tr?nh d?ng nh?m khi javac ch? warning.
