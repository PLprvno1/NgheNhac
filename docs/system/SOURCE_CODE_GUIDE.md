# Hướng dẫn đọc source

Gốc Java: `app/src/main/java/com/example/nghenhac/` (dưới đây viết tắt là `…/`). Dự án có khoảng 156 file Java (~20.000 dòng) và 4 module Python.

## Lộ trình đọc (từ cơ bản đến nâng cao)

### Bước 1 – Mô hình dữ liệu (30 phút)

| File | Cần hiểu |
|---|---|
| `…/domain/model/MusicTrack.java` | Đối tượng bài hát dùng chung mọi nguồn: `key`, `title`, `artistOrChannel`, `album`, `artwork`, `durationMs`. |
| `…/domain/model/TrackKey.java`, `MusicSource.java` | Định danh `SOURCE:id`; `storageKey()` / `parse()`. |
| `…/data/database/MusicDatabase.java` | `@Database` v3 và hai migration. |
| `…/data/database/LibraryDao.java` | Các truy vấn; chú ý `ensureTrack` (lưu metadata trước khi tạo khoá ngoại) và các `@Transaction`. |

### Bước 2 – Khởi động và tầng ứng dụng

| File | Cần hiểu |
|---|---|
| `…/app/MusicApplication.java` | `onCreate()` tạo mọi singleton; `openScope()` tạo lại repository khi đổi tài khoản. Có hai executor: `libraryWorker`, `snapshotWorker`. |
| `…/MainActivity.java` | `AccountGate.allowed()`, BottomNavigation với 4 Fragment, Mini Player, xin quyền. |
| `…/account/AccountSession.java` | `scope()`, `enterGuest()`, `enterAccount(uid)`, `leave()`, `generation()`, listener `beforeSwitch`/`afterSwitch`. |
| `…/account/AccountScope.java` | `databaseName()`, `prefs()`, `folder()`, `idFor(uid)` (SHA-256). |
| `…/account/AccountGate.java` | `ActivityLifecycleCallbacks` chuyển về Login khi chưa chọn không gian. |
| `…/account/FirebaseAccounts.java` | Lớp duy nhất gọi Firebase: `signIn`, `register`, `resetPassword`, `rename`, `signOut`, dịch lỗi sang tiếng Việt. |

### Bước 3 – MVVM qua một màn hình

Đọc theo cặp:
- `…/ui/search/SearchFragment.java` + `SearchViewModel.java`: `request()` có debounce, `CancellationSignal`; `State` bất biến phát qua `LiveData`.
- `…/ui/library/LibraryFragment.java` + `LibraryViewModel.java` + `LibraryGroups.java`: nhóm và sắp xếp thuần logic, có unit test.
- `…/ui/TrackAdapter.java`: `ListAdapter` + `DiffUtil`, dùng chung cho mọi danh sách bài.

### Bước 4 – Repository và nguồn dữ liệu

| File | Vai trò |
|---|---|
| `…/data/repository/MusicRepository.java` | `search()` (Local/YouTube), `localTracks()`, `setFavorite()`, `beginListening()`/`checkpointListening()`, `importTrack()`/`importFolder()`. |
| `…/data/repository/PersonalLibrary.java` | Playlist (`create`, `add`, `reorder`, `remove`, `setCover`), lịch sử, saved links. |
| `…/data/local/LocalMusicProvider.java` | `scan()` MediaStore, `importDocument()`/`readTree()` (SAF), `embeddedArtwork()`. |
| `…/data/youtube/YouTubeSearch.java` | Gọi HTTP YouTube Data API v3. |
| `…/data/soundcloud/SoundCloudSearchClient.java` | `page()`: Tavily → chuẩn hoá → oEmbed; `TavilySearchClient`, `SoundCloudEmbedClient`. |

### Bước 5 – Phát nhạc (phần quan trọng nhất khi bảo vệ)

| File | Vai trò |
|---|---|
| `…/playback/nativeaudio/AudioPlaybackService.java` | `MediaSessionService`. Tạo **1 ExoPlayer** (`ExoPlayer.Builder`, `ResolvingDataSource` cho SoundCloud, `AudioAttributes`, `setHandleAudioBecomingNoisy`) và **1 MediaSession**. Chứa `resolveStream()`, `recoverStream()`, `captureSnapshot()`/`restore()`, `tracker()`, `updateWakeMode()`. |
| `…/playback/nativeaudio/NativePlayback.java` | Mặt tiền phía UI: `connect()`, `play()`, `playNativeItems()`, `toggle()`, `next()`, `enqueue()`, `move()`; LiveData `state()`, `queue()`, `notices()`. |
| `…/playback/nativeaudio/PlaybackOwnership.java` | Đảm bảo chỉ một nguồn phát (native hoặc IFrame/Widget); chủ sở hữu cũ không ghi đè được phiên mới. |
| `…/playback/nativeaudio/QueueMedia.java`, `QueueEdit.java` | Chuyển `MusicTrack` ↔ `MediaItem`; lệnh sửa queue gửi qua `SessionCommand`. |
| `…/playback/nativeaudio/PlaybackSnapshot.java` | Lưu/khôi phục queue (JSON trong prefs); kiểm tra URI đọc được, không lưu URL ký. |
| `…/playback/nativeaudio/ListeningTracker.java` | Ghi `listening_events`; tiêu chí `qualified`. |
| `…/ui/library/MixedQueue.java` | `prepare()`: dựng queue trộn nguồn, local-first, loại bài không phát được. |
| `…/playback/soundcloud/SoundCloudStream.java` | permalink → URL HLS ngắn hạn; cache RAM; gộp lời gọi trùng; `prewarm()`. |
| `…/playback/soundcloud/SoundCloudNativeLauncher.java`, `SoundCloudDiscoveryActivity.openPublicLink()` | Thứ tự hybrid: bản tải → native → Widget khi người dùng chọn. |
| `…/playback/youtube/YouTubePlayerActivity.java` + `assets/youtube-player.html` | IFrame API trong WebView. |
| `SleepTimer.java`, `SessionEqualizer.java`, `LocalAudioTools.java` | Hẹn giờ, EQ (`audiofx.Equalizer`), Visualizer. |

Quan hệ gọi khi bấm phát một bài local:

```
TrackAdapter (click) → Fragment → NativePlayback.play(list, track)
  → MediaController.setMediaItems(...) + prepare + play   [IPC Media3]
  → AudioPlaybackService (MediaSession.Callback: validItems/canChangeQueue)
  → ExoPlayer phát → Player.Listener → ListeningTracker / PlaybackSnapshot
  → MediaController listener → NativePlayback LiveData → Mini/Full Player cập nhật
```

### Bước 6 – Tải về và chuyển đổi (Demo)

`…/ui/download/SoundCloudDownloadAction.java` → `…/data/download/DownloadRepository.java` (`start`, `retry`, `cancel`, `reconcileFiles`, `transfer`) → `TransferService.java` → `resolver/PythonMediaResolver.java` → `AudioDownloadClient.java` (Range/resume) → `AudioConverter.java` (MediaCodec + `Mp3Encoder` JNI, decode và encode chạy song song) → `DownloadFileStore.java` (MediaStore).

Phần Python nằm ở `pythonresolver/src/main/python/`:
- `soundcloud_stream.py`: stream HLS;
- `soundcloud_resolver.py`: tải bản gốc;
- `youtube_resolver.py`;
- `audio_resolver.py`: nguồn CCC thử nghiệm.

Cầu nối Java: `pythonresolver/src/main/java/com/example/nghenhac/python/EmbeddedPythonBridge.java`.

### Bước 7 – Cá nhân hoá

`…/ui/personal/RecommendationEngine.java` (`signals()`, chấm điểm), `PersonalizationModel.java`, `PersonalizationActivity.java`, `WrappedActivity.java`, `…/ui/stats/ListeningStatistics.java`.

## Những điểm cần nắm để bảo vệ

1. **Một ExoPlayer, một MediaSession** nằm trong service; UI chỉ là `MediaController`. Nhờ vậy app phát nền, có notification và điều khiển từ lockscreen hoặc tai nghe.
2. **Tách identity:** `TrackKey` ≠ `mediaId` ≠ URL phát. URL ký của SoundCloud chỉ tồn tại trong RAM.
3. **Đa tài khoản bằng nhiều file DB** cùng schema, không thêm cột `ownerId`; `generation` chặn callback đến muộn.
4. **Không chặn main thread:** I/O chạy trên executor; `LiveData.postValue`; tìm kiếm có huỷ.
5. **Demo và Standard** khác nhau ở module Python và các cờ `BuildConfig`.
6. **Kiểm thử:**
   - `app/src/test` (92 unit test JVM);
   - `app/src/androidTest` (61 lớp instrumentation, đặt tên theo task, ví dụ `Task19AAccountTest`, `Task18BPerformanceTest`).
