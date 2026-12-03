# CHANGELOG – TASK 15

Baseline: `32f55a3` ("for research"). Working tree ban đầu đã có hai thay đổi chưa commit của người dùng: `.idea/misc.xml` và `pythonresolver/build.gradle.kts` (Chaquopy `3.13` → `3.12`). TASK 15 giữ nguyên hai thay đổi này và không commit hoặc push.

## Dependency
- `gradle/libs.versions.toml`, `app/build.gradle.kts`: thêm `androidx.media3:media3-exoplayer-hls:1.11.1`, cùng version ref `media3` với exoplayer/session. Module này cung cấp `HlsMediaSource` cho AAC HLS (fMP4) của SoundCloud. Đây là dependency duy nhất được thêm.
- `app/build.gradle.kts`: thêm BuildConfig `SOUNDCLOUD_NATIVE_STREAM_ENABLED`. Giá trị là `true` khi có `:pythonresolver` và `-PsoundcloudNativeStream` khác `false`. Release luôn là `false`.

## Python (Demo)
- Mới: `pythonresolver/src/main/python/soundcloud_stream.py`, hàm `resolve_stream`:
  - Chỉ nhận permalink track đơn và public.
  - Từ chối track BLOCK, SNIP, private hoặc preview, cùng mọi định dạng DRM/encrypted.
  - Chỉ dùng `hls_aac` và không gọi endpoint download gốc.
  - Các host được phép kết nối: `soundcloud.com`, `a-v2.sndcdn.com/assets/*.js`, `api-v2 /resolve`, `api-v2 /media/.../stream/hls`.
  - Giới hạn 16 request và timeout 12 s cho mỗi request. Không dùng cookie, token hay login.
  - Client id công khai chỉ giữ trong RAM, không log và không trả về Java.
- `EmbeddedPythonBridge.soundcloudStream(Context,String)`.
- `soundcloud_resolver.py` (chỉ tải về) **không đổi**.

## Java
- Mới: `playback/soundcloud/SoundCloudStream`. Lớp này resolve permalink thành URL HLS, cache trong RAM với biên hết hạn 15 phút, timeout 40 s, kiểm tra host, phân loại lỗi vĩnh viễn hoặc tạm thời, có `preflight` hủy được và hai test hook chỉ dùng cho debug.
- Mới: `playback/soundcloud/SoundCloudNativeLauncher`. Lớp này tạo queue từ track đơn, chạy preflight với chống stale, khi thành công gọi `playNativeItems` rồi mở Full Player, khi bị từ chối hiện dialog có Thử lại và Widget foreground.
- `AudioPlaybackService`:
  - Dùng `ResolvingDataSource` cùng `DefaultMediaSourceFactory`, và `StreamLoadPolicy`.
  - Thêm `resolveStream`, `updateWakeMode`, `recoverStream`, `streamError` và `httpStatus`.
  - `validItems` chấp nhận item native; đồng bộ biến `wakeMode` với PoC fixtures.
- `QueueMedia`: thêm `soundCloud(...)`, `isSoundCloudStream`, `isNative`. `create` chấp nhận item native. Item stream có mime HLS và custom cache key là permalink.
- `NativePlayback`: thêm `playNativeItems` (mượn controller tạm thời khi chưa có client). `publish`, `skipBy` và `setSpeed` dùng `isNative`.
- `QueueEdit.insert`, `LocalAudioTools.sync`: dùng `isNative`. Nhờ đó Sleep Timer, EQ và tín hiệu PCM chạy được với stream.
- `PlaybackSnapshot`: lưu và khôi phục permalink SoundCloud mà không truy cập mạng khi restore; giới hạn vị trí theo duration trong metadata.
- `SoundCloudDiscoveryActivity.openPublicLink(..., queue, start)`: áp dụng thứ tự Hybrid local → native → Widget.
- `SearchFragment.openSoundCloud`: chạm vào một track sẽ đưa các track đơn đang hiển thị vào queue.
- `AudioPlayerActivity`: menu EQ và Sleep hiện cho mọi item native. Lyrics, Visualizer và thông tin track vẫn chỉ dành cho LOCAL.
- `Ui.readCover`: chỉ đọc artwork nhúng từ `content://`, tránh MediaMetadataRetriever truy cập mạng với permalink.
- Mới: `res/values/strings_soundcloud_stream.xml` (tiếng Việt).

## Yêu cầu bổ sung: tốc độ tải YouTube
- `data/download/AudioDownloadClient`: thêm `downloadChunked`, `openYouTube`, `contentRange`. Nguồn `YTDLP_YOUTUBE:` được tải theo các khối `Range` 10 MiB thay cho một GET bị giới hạn ~11 KiB/s. Chi tiết trong [YOUTUBE_DOWNLOAD_SPEED](YOUTUBE_DOWNLOAD_SPEED.md).
- Mới: `app/src/test/.../data/download/YouTubeChunkedDownloadTest` (3 test).
- `data/download/AudioConverter`:
  - Copy PCM 16-bit theo khối, ghi file có buffer, vòng decode không sleep thừa.
  - Pipeline decode và encode LAME (luồng `mp3-encoder`).
  - Log profile chỉ ở bản debug.
  - MP3 output trùng từng byte với bản gốc.
- `data/download/Mp3Encoder`: thêm `write(short[], int, OutputStream)` và `blockSize()`.
- `AudioPlaybackService.restore`: item SoundCloud trong snapshot không còn được `prepare()` khi service khởi động. Python và mạng chỉ chạy khi người dùng phát.
- Mới: `app/src/androidTest/.../data/download/Task15YouTubeDownloadSpeedTest`, chỉ chạy khi có `-e youtubeSpeed true`. Test resolve, tải bằng Range, chuyển MP3, ghi SHA-256 rồi xóa bản tải.

## Test
- Mới: `app/src/test/.../playback/soundcloud/SoundCloudStreamPolicyTest` (5 test JVM).
- Mới: `app/src/androidTest/.../playback/Task15SoundCloudStreamTest`. Các test live chỉ chạy khi có `-e liveSoundCloud true`. Nếu không có tham số này, test được skip qua `Assume`.
