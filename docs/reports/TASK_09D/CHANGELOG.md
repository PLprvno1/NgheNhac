# Thay đổi TASK 09D

## Thêm
- pythonresolver/src/main/python/soundcloud_resolver.py: SoundcloudIE public single-track, uploader-enabled original only, bounded transport và blocker codes.
- SoundCloudDownloadRequest và SoundCloudDirectDescriptor: identity/generation/permission/media/header/redirect guards.
- strings_soundcloud_download.xml: resolving/auth/disabled/limit/failure thông báo.
- SoundCloudDirectTransportTest:5unit; Task09DSoundCloudGuardsTest:2instrumentation; Task09DSoundCloudTest:Widget/live/blocker/playlist/manager/regression.

## Mở rộng
- EmbeddedPythonBridge.soundcloudResolve, cùng runtime hiện có.
- PythonMediaResolver.soundcloudDirect, cùng worker/queue/deadline và loại kết quả stale.
- DownloadSourceResolver nhận source/header RAM.
- AudioDownloadClient nhận source SoundCloud theo validator riêng.
- DownloadRepository nhận namespace mới/attribution, không đổi schema hoặc encode.
- OnlineDownloadAction thêm đường trực tiếp SoundCloud, trạng thái và confirmation guards.
- SoundCloudPlayerActivity/soundcloud-player.html xác minh current sound và vô hiệu identity khi đổi bài.
- Gradle thêm SOUNDCLOUD_DIRECT_RESOLVER_ENABLED qua -PsoundcloudDirectResolver=true, cần module Python; release luôn false.

## Giữ nguyên
Windows app.py; YouTube Python resolver/descriptor; Room sources/schema; XML layouts; MediaCodec/LAME/MP3 encoder; native player/AudioPlaybackService/MediaSessionService. Có thay các adapter chung nhưng hồi quy YouTube/local/manager đã qua. Xem logs/source-comparison.json đối chiếu baseline đầu task, không dùng git status toàn project để quy các thay đổi cũ thành TASK09D.

Không tạo Python runtime, downloader, ExoPlayer, backend, release/AAB, ZIP hoặc commit/push mới.
