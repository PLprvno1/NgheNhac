# Công nghệ, thư viện và API

Mọi phiên bản dưới đây lấy từ `gradle/libs.versions.toml`, `app/build.gradle.kts`, `pythonresolver/build.gradle.kts`, `settings.gradle.kts` và `gradle-wrapper.properties`.

## 1. Ngôn ngữ và nền tảng

| Hạng mục | Giá trị |
|---|---|
| Ngôn ngữ ứng dụng | **Java 17** (`sourceCompatibility`/`targetCompatibility` 17), giao diện **XML** + ViewBinding |
| Ngôn ngữ phụ | Python 3.12 (chỉ Demo, resolver nhúng); C (JNI encoder MP3, build sẵn thành `.so`) |
| Android SDK | `minSdk 24`, `targetSdk 37`, `compileSdk 37` |
| ABI native | `arm64-v8a`, `x86_64` |
| Build tool | Gradle **9.5.0** (wrapper), Android Gradle Plugin **9.3.3**, Kotlin DSL (`*.gradle.kts`), Version Catalog |
| Plugin khác | `com.google.gms.google-services` **4.6.0**; `com.chaquo.python` **17.2.0** (chỉ `:pythonresolver`); `org.gradle.toolchains.foojay-resolver-convention` **1.0.0** |

## 2. Thư viện trực tiếp

| Thư viện | Phiên bản | Loại | Dùng để |
|---|---|---|---|
| `androidx.appcompat:appcompat` | 1.8.0 | Thư viện | Activity, theme Sáng/Tối (`AppCompatDelegate`) |
| `com.google.android.material:material` | 1.14.0 | Thư viện UI | Material 3: BottomNavigation, Chip, BottomSheet, Snackbar |
| `androidx.activity:activity-ktx` | 1.13.0 | Thư viện | Activity Result API (chọn file, xin quyền) |
| `androidx.constraintlayout:constraintlayout` | 2.2.2 | Thư viện UI | Bố cục XML |
| `androidx.fragment:fragment` | 1.8.9 | Thư viện | 4 tab chính là Fragment |
| `androidx.recyclerview:recyclerview` | 1.4.0 | Thư viện UI | Danh sách + `ListAdapter`/`DiffUtil` |
| `androidx.lifecycle:lifecycle-viewmodel` / `-livedata` | 2.10.0 | Thư viện kiến trúc | MVVM |
| `androidx.room:room-runtime` + `room-compiler` (annotationProcessor) | 2.8.4 | ORM/SQLite | DB schema v3, migration 1→2→3, schema export `app/schemas` |
| `androidx.media3:media3-exoplayer` | 1.11.1 | Thư viện media | Engine phát native duy nhất |
| `androidx.media3:media3-session` | 1.11.1 | Thư viện media | `MediaSessionService`, `MediaController`, notification/lockscreen |
| `androidx.media3:media3-exoplayer-hls` | 1.11.1 | Thư viện media | Phát AAC HLS của SoundCloud |
| `com.google.firebase:firebase-bom` | 35.2.0 | BoM | Quản lý phiên bản Firebase |
| `com.google.firebase:firebase-auth` | (theo BoM) | SDK | Email/Password Authentication |
| `yt-dlp` (pip, Chaquopy) | 2026.11.23 | Thư viện Python | Trích xuất metadata/locator YouTube & SoundCloud (chỉ Demo) |
| LAME (`libmp3lame.so`) + `libnghenhac_encoder.so` | build sẵn | Thư viện native | Mã hoá MP3 192 kbps |
| Test: `junit` 4.13.2, `androidx.test.ext:junit` 1.3.0, `espresso-core` 3.7.0 | | Thư viện test | Unit test (JVM) và instrumentation |

## 3. Android Framework API chính

| API | Lớp sử dụng | Vai trò |
|---|---|---|
| `MediaStore.Audio` + `ContentResolver` | `LocalMusicProvider`, `DownloadFileStore` | Quét nhạc thiết bị; ghi MP3 vào `Music/NgheNhac/` với `IS_PENDING` |
| Storage Access Framework (`ACTION_OPEN_DOCUMENT(_TREE)`) | `LocalMusicProvider.importDocument/readTree` | Nhập file/thư mục ngoài MediaStore |
| `ContentObserver` | `LocalMediaObserver` | Gom thay đổi MediaStore thành một lần làm mới |
| `MediaExtractor` + `MediaCodec` | `AudioConverter` | Giải mã audio về PCM trước khi mã hoá MP3 |
| `MediaMetadataRetriever` | `LocalMusicProvider.embeddedArtwork` | Ảnh bìa nhúng |
| `android.media.audiofx.Equalizer` | `SessionEqualizer` | EQ theo audio session của ExoPlayer |
| `android.media.audiofx.Visualizer` (cần `RECORD_AUDIO`) | `LocalAudioTools` | Phổ/sóng cho Visualizer |
| Foreground Service (`mediaPlayback`, `dataSync`) | `AudioPlaybackService`, `TransferService` | Phát nền; tải nhạc nền |
| `NotificationCompat` / Media3 notification | các service trên | Notification phát nhạc và tiến độ tải |
| `WebView` | `YouTubePlayerActivity`, `SoundCloudPlayerActivity` (debug) | Nhúng IFrame/Widget chính thức |
| `SharedPreferences` | nhiều lớp | Cấu hình, queue snapshot, phiên tài khoản |
| `ActivityLifecycleCallbacks` | `AccountGate` | Chặn mọi màn hình khi chưa chọn không gian dữ liệu |

Quyền trong `AndroidManifest.xml`: `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_MEDIA_AUDIO` (`READ_EXTERNAL_STORAGE` khi API ≤ 32), `RECORD_AUDIO` (chỉ Visualizer), `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_DATA_SYNC`, `WAKE_LOCK`.

## 4. API và endpoint bên ngoài thực sự được gọi

| Dịch vụ | Endpoint / phương thức | Lớp | Xác thực | Giới hạn |
|---|---|---|---|---|
| **YouTube Data API v3** | `GET https://www.googleapis.com/youtube/v3/search`, `/videos`, `/playlistItems`, `/channels`, `/playlists` (`part=snippet[,contentDetails,status]`, `videoCategoryId=10`, `maxResults` 8–12) | `YouTubeSearch` | Header `x-goog-api-key` (khoá từ `youtube.local.properties`) + `X-Android-Package`/`X-Android-Cert` | Quota theo ngày của Google Cloud; app có cache (`ExpiringLru`) và xử lý lỗi quota |
| **YouTube IFrame Player API** | `https://www.youtube.com/iframe_api`, `https://www.youtube.com/embed/…` | `assets/youtube-player.html` trong `YouTubePlayerActivity` | Không | Chỉ phát khi màn hình mở (điều khoản YouTube); không phát nền |
| **Tavily Search API** | `POST https://api.tavily.com/search` (`include_domains=["soundcloud.com"]`, `search_depth=basic`); `GET /usage` | `TavilySearchClient` | Header `Authorization: Bearer <key>` (khoá từ `tavily.local.properties`) | Credit gói miễn phí; app kiểm tra `/usage`, báo `QUOTA_EXCEEDED` |
| **SoundCloud oEmbed** | `GET https://soundcloud.com/oembed?format=json&url=…` | `SoundCloudEmbedClient` | Không | Chỉ metadata public (tiêu đề, ảnh, HTML widget) |
| **SoundCloud Widget** | `w.soundcloud.com/player` (HTML lấy từ oEmbed) | `SoundCloudPlayerActivity` (chỉ debug) | Không | Foreground, không phát nền |
| **SoundCloud API nội bộ** (qua yt-dlp) | `api-v2.soundcloud.com` (resolve, transcodings, download), media host `playback.media-streaming.soundcloud.cloud`, `*.sndcdn.com` | `soundcloud_stream.py`, `soundcloud_resolver.py` | `client_id` public mà web SoundCloud dùng (yt-dlp tự lấy, không lưu, không log) | **Không chính thức**; chỉ Demo debug; chỉ track public `policy=ALLOW/MONETIZE`; URL ký hết hạn sau vài phút |
| **YouTube web** (qua yt-dlp) | `www.youtube.com` | `youtube_resolver.py` | Không | Không chính thức; chỉ Demo; không giải mã chữ ký |
| **Firebase Authentication** | SDK `FirebaseAuth`: `signInWithEmailAndPassword`, `createUserWithEmailAndPassword`, `updateProfile`, `sendPasswordResetEmail`, `signOut` | `FirebaseAccounts` | Cấu hình `app/google-services.json` (không commit) | Gói Spark; chỉ provider Email/Password |

Mọi kết nối tải file đi qua `DownloadNetworkPolicy` (kiểm tra HTTPS và host, cả khi redirect). User-Agent tải: `NgheNhac/1.0 (Android education project)`.

## 5. Phân biệt các khái niệm

| Loại | Ví dụ trong dự án |
|---|---|
| **API web (dịch vụ)** | YouTube Data API v3, Tavily Search, SoundCloud oEmbed, Firebase Auth backend |
| **SDK / thư viện** | Firebase Auth SDK, Media3, Room, Material, yt-dlp, LAME |
| **Framework** | Android Framework (Activity, Service, MediaStore, MediaCodec), AndroidX Lifecycle (MVVM) |
| **Giao thức / định dạng** | HTTPS/REST + JSON, HLS (`.m3u8`, AAC 160 kbps), MP3 (ID3v2), LRC (lời bài hát) |
| **Công cụ build** | Gradle, AGP, Chaquopy, google-services plugin, Room annotation processor |

## 6. Bí mật và cấu hình

- `youtube.local.properties`, `tavily.local.properties`, `app/google-services.json` đều nằm trong `.gitignore`; repo chỉ có file `*.example`.
- Khoá được đưa vào `BuildConfig` của bản **debug** để chạy demo; bản `release` đặt rỗng. Vì vậy **APK debug chứa khoá API**, không được chia sẻ công khai.
- App không lưu mật khẩu hay token (Firebase SDK tự quản lý phiên) và không log URL stream đã ký (`SoundCloudStream.Resolved.toString()` cố ý ẩn URL).
