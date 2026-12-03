# NgheNhac – Tổng quan hệ thống

## 1. Mục đích và phạm vi

NgheNhac là ứng dụng nghe nhạc Android (Java/XML) cho đồ án môn học. Ứng dụng gom ba nguồn nhạc vào một giao diện:

| Nguồn | Tìm kiếm | Phát | Tải về |
|---|---|---|---|
| **Local** (MediaStore, file nhập qua SAF) | Chỉ mục cục bộ | ExoPlayer native, phát nền | – (đã là file) |
| **YouTube** | YouTube Data API v3 | IFrame Player trong WebView (foreground) | Chỉ Demo, qua resolver nhúng |
| **SoundCloud** (track public) | Tavily Search + oEmbed | Demo: ExoPlayer native (AAC HLS). Standard: Widget hoặc mở ngoài | Chỉ Demo, chỉ khi uploader cho phép tải bản gốc |

Ngoài phát nhạc, app có: Thư viện (nhóm theo Nghệ sĩ/Album/Thư mục), Yêu thích, Playlist, hàng đợi trộn nguồn (MixedQueue), Download Manager và chuyển đổi MP3, Equalizer, Sleep Timer, Lyrics (LRC), Visualizer, Lịch sử, Gợi ý, Smart Playlist, Wrapped, thống kê, giao diện Sáng/Tối, Firebase Authentication (Email/Password) và chế độ Khách với dữ liệu tách theo UID.

**Ngoài phạm vi:** backend riêng, Cloud Sync, Google Sign-In, backup, phát hành trên Store. Toàn bộ dữ liệu cá nhân chỉ lưu trên máy.

## 2. Kiến trúc tổng thể: MVVM + Repository

- **View** (`Activity`/`Fragment` + ViewBinding, XML) chỉ hiển thị và chuyển thao tác cho ViewModel.
- **ViewModel** (`androidx.lifecycle.ViewModel`/`AndroidViewModel`, `LiveData`) giữ trạng thái màn hình và chạy tác vụ nền bằng executor; không giữ tham chiếu `View`.
- **Repository** gom nguồn dữ liệu: `MusicRepository` (Local + YouTube + Room), `PersonalLibrary` (playlist, lịch sử, link), `DownloadRepository`, `SoundCloudSearchClient`, `LyricsRepository`, `SearchHistory`.
- **Data source:** Room (`MusicDatabase`, `LibraryDao`, `DownloadDao`), MediaStore/SAF (`LocalMusicProvider`), HTTP (`YouTubeSearch`, `TavilySearchClient`, `SoundCloudEmbedClient`, `AudioDownloadClient`), Python nhúng (`EmbeddedPythonBridge`, chỉ Demo).
- **Playback layer:** `NativePlayback` (phía UI, giữ `MediaController`) ↔ `AudioPlaybackService` (`MediaSessionService`, sở hữu **một** `ExoPlayer` và **một** `MediaSession`).
- **Composition root:** `MusicApplication` tạo và giữ các singleton; khi đổi tài khoản, `openScope()` tạo lại repository theo DB của không gian mới.

```mermaid
flowchart TB
  subgraph UI["UI (Activity/Fragment + XML)"]
    Main[MainActivity<br/>Home/Search/Library/Favorites]
    Player[AudioPlayerActivity / QueueActivity]
    Acc[LoginActivity / AccountActivity]
    YT[YouTubePlayerActivity<br/>IFrame WebView]
    DL[DownloadManagerActivity]
  end
  subgraph VM["ViewModel (LiveData)"]
    SVM[SearchViewModel] --- LVM[LibraryViewModel] --- PVM[PersonalViewModel] --- HVM[HomeViewModel]
  end
  subgraph Repo["Repository"]
    MR[MusicRepository] --- PL[PersonalLibrary] --- DR[DownloadRepository] --- SC[SoundCloudSearchClient]
  end
  subgraph Data["Nguồn dữ liệu"]
    Room[(Room v3<br/>nghenhac.db / nghenhac_u_*.db)]
    MS[MediaStore / SAF]
    API[YouTube Data API · Tavily · SoundCloud oEmbed]
    Py[Python nhúng yt-dlp<br/>chỉ Demo]
  end
  subgraph PB["Playback"]
    NP[NativePlayback<br/>MediaController] --> Svc[AudioPlaybackService<br/>1 ExoPlayer + 1 MediaSession]
  end
  App[MusicApplication<br/>AccountSession · openScope] -.tạo.-> Repo
  UI --> VM --> Repo --> Data
  UI --> NP
  Svc --> Room
  Svc --> Py
  Acc --> FB[Firebase Auth]
```

## 3. Cấu trúc module và package

| Module | Vai trò |
|---|---|
| `:app` | Toàn bộ ứng dụng. Source `src/main`; `src/debug` chứa công cụ debug (SoundCloud Widget, Developer Tools). |
| `:pythonresolver` | Chỉ có trong Demo. Thư viện Android chứa Chaquopy + Python 3.12 + `yt-dlp`, và `EmbeddedPythonBridge`. |

Package dưới `app/src/main/java/com/example/nghenhac/`:

| Package | Nội dung |
|---|---|
| `app` | `MusicApplication` (composition root). |
| `account` | `AccountSession`, `AccountScope`, `AccountGate`, `FirebaseAccounts`, `GuestImport`. |
| `domain.model` | `MusicTrack`, `TrackKey`, `MusicSource`, `SearchRequest`, `SearchPage`, `PlaybackCapabilities`. |
| `data.database` | Room: `MusicDatabase`, các `*Entity`, `LibraryDao`, `LibraryRows`. |
| `data.local` | `LocalMusicProvider` (MediaStore/SAF), `LocalMediaObserver`, `LibraryFacts`. |
| `data.repository` | `MusicRepository`, `PersonalLibrary`, `SearchHistory`, `LocalSearchIndex`, `ExpiringLru`. |
| `data.youtube` | `YouTubeSearch` (HTTP), `YouTubeMusicProvider`, lỗi/quota. |
| `data.soundcloud` | `SoundCloudSearchClient`, `TavilySearchClient`, `SoundCloudResultNormalizer`. |
| `data.download` (+ `resolver`) | `DownloadRepository`, `TransferService`, `AudioDownloadClient`, `AudioConverter`, `Mp3Encoder` (JNI LAME), `DownloadFileStore`, các resolver. |
| `data.lyrics` | `LyricsRepository`, `LyricsParser` (LRC). |
| `playback.nativeaudio` | `AudioPlaybackService`, `NativePlayback`, `PlaybackSnapshot`, `QueueMedia`, `QueueEdit`, `ListeningTracker`, `PlaybackOwnership`, `SleepTimer`, `SessionEqualizer`, `LocalAudioTools` (Visualizer). |
| `playback.soundcloud` | `SoundCloudStream`, `SoundCloudNativeLauncher`, `SoundCloudIdentity`, `SoundCloudEmbedClient`, màn Discovery/Share. |
| `playback.youtube` | `YouTubePlayerActivity` (IFrame). |
| `ui.*` | `home`, `search`, `library`, `favorites`, `player`, `download`, `personal`, `stats`, `settings`, `account`, `discovery`. |

Tài nguyên: `res/layout` (XML), `res/values(-night)` (theme Sáng/Tối, chuỗi tiếng Việt), `assets/youtube-player.html`, `jniLibs/{arm64-v8a,x86_64}/libmp3lame.so` + `libnghenhac_encoder.so`, `app/schemas/` (schema Room 1–3).

## 4. Hai cấu hình build: Demo và Standard

Chọn bằng Gradle property `demoDownloads` (mặc định `true`).

| | **Demo** (mặc định) | **Standard** (`-PdemoDownloads=false`) |
|---|---|---|
| Thư mục build | `app/build-demo` | `app/build-standard` |
| Module `:pythonresolver` | Có (Python + yt-dlp, APK ≈ 58 MB) | Không |
| SoundCloud phát | Native ExoPlayer (AAC HLS), phát nền | Widget (bản debug) hoặc mở ngoài trình duyệt/app SoundCloud |
| Tải YouTube/SoundCloud | Có (resolver nhúng) | Không |
| Local, YouTube IFrame, Thư viện, tài khoản… | Có | Có |

Cờ thực tế trong `BuildConfig`: `PYTHON_RESOLVER_ENABLED`, `YOUTUBE_DIRECT_RESOLVER_ENABLED`, `SOUNDCLOUD_DIRECT_RESOLVER_ENABLED`, `SOUNDCLOUD_NATIVE_STREAM_ENABLED`, `DEMO_DOWNLOAD_BUILD`. Bản `release` ép tất cả về `false` và xoá API key.

> Tính năng SoundCloud native và tải nhạc dùng API nội bộ không công khai của SoundCloud/YouTube qua yt-dlp. Chúng chỉ phục vụ trình diễn trong lớp học (Demo, debug), **không** phải tính năng phát hành công khai.
