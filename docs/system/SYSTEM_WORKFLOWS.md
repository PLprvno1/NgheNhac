# Các luồng nghiệp vụ

Mỗi luồng ghi: **đầu vào → xử lý → đầu ra**, lớp chịu trách nhiệm và cách xử lý lỗi. Đường dẫn gốc của các lớp: `app/src/main/java/com/example/nghenhac/`.

## 1. Khởi động ứng dụng

```mermaid
sequenceDiagram
  participant OS as Android
  participant App as MusicApplication
  participant S as AccountSession
  participant G as AccountGate
  participant M as MainActivity
  OS->>App: onCreate()
  App->>App: theme (Appearance.mode), mở sharedDatabase "nghenhac.db"
  App->>App: DownloadRepository, YouTubeMusicProvider, LocalMusicProvider
  App->>S: new AccountSession(..., FirebaseAccounts::signedInUid)
  S-->>App: scope đã lưu (guest / firebase+uid / chưa chọn)
  App->>App: openScope(scope) → repository, personal, searchHistory
  App->>G: AccountGate.install()
  App->>App: playback = new NativePlayback()
  OS->>M: onCreate()
  M->>G: allowed()? nếu chưa chọn không gian → LoginActivity
  M->>M: Home / Search / Library / Favorites (Fragment)
```

- **Đầu vào:** prefs `account_session` (`mode`, `uid`).
- **Xử lý:**
  - Firebase chỉ được hỏi (`FirebaseAccounts.signedInUid()`) khi mode đã lưu là `firebase` và SDK phải báo đúng UID đó. Khách và màn Login không khởi tạo Firebase (TASK 18B).
  - Queue cũ được khôi phục ở trạng thái **tạm dừng** khi `AudioPlaybackService` được kết nối (`loadSnapshot` → `restore`).
- **Đầu ra:** Home của không gian đang chọn, hoặc `LoginActivity`.
- **Lỗi:** UID không khớp hoặc không có user Firebase → không giả đăng nhập, quay về Login. DB được mở bằng `addMigrations(1→2, 2→3)`, không dùng destructive migration.

## 2. Đăng ký, đăng nhập, Khách, chuyển tài khoản

```mermaid
flowchart LR
  L[LoginActivity] -->|Email + mật khẩu| FA[FirebaseAccounts.signIn]
  R[RegisterActivity] -->|tên, email, mật khẩu| FR[FirebaseAccounts.register<br/>+ updateProfile]
  L -->|Sử dụng không cần đăng nhập| EG[AccountSession.enterGuest]
  FA -->|uid| EA[AccountSession.enterAccount uid]
  FR -->|uid| EA
  EA --> ACT[activate: beforeSwitch → generation++ → openScope → commit → afterSwitch]
  EG --> ACT
  ACT --> RS[AccountFlow: khởi động lại UI → MainActivity]
  AA[AccountActivity] -->|Đăng xuất / Chuyển tài khoản| LV[AccountSession.leave + FirebaseAccounts.signOut] --> L
  AA -->|Nhập dữ liệu Khách| GI[GuestImport.run]
```

- **Đầu vào:** email, mật khẩu, tên hiển thị. Form được kiểm tra phía client trong `AccountFlow`: email hợp lệ, mật khẩu ≥ 6 ký tự, tên ≥ 2 ký tự.
- **Xử lý khi đổi không gian** (`AccountSession.activate`, chạy trên main thread):
  1. `beforeSwitch` (trong service): pause, kết thúc event nghe, lưu snapshot queue cũ, `stop` + `clearMediaItems`.
  2. `generation++`, `openScope(next)`, lưu lựa chọn bằng `commit()`.
  3. `afterSwitch`: gắn tracker và snapshot store mới, khôi phục queue của không gian mới ở trạng thái tạm dừng.
- **Đầu ra:** UI được tạo lại hoàn toàn với dữ liệu của không gian mới.
- **Lỗi:**
  - `FirebaseAccounts` chuyển lỗi SDK sang tiếng Việt: mất mạng, email đã tồn tại, mật khẩu yếu, email sai, sai thông tin, lỗi khác.
  - Callback đến muộn của không gian cũ bị loại nhờ kiểm tra `generation`; tracker và snapshot giữ store cũ nên không ghi nhầm sang tài khoản mới.

## 3. Tìm kiếm Local, YouTube và SoundCloud

```mermaid
flowchart TB
  U[SearchFragment: nhập từ khoá, chọn chip nguồn] --> V[SearchViewModel.request<br/>debounce 220 ms cho nguồn online, hủy bằng CancellationSignal]
  V -->|Thiết bị| L[MusicRepository.search → LocalSearchIndex<br/>bỏ dấu tiếng Việt, cache theo revision]
  V -->|YouTube| Y[YouTubeMusicProvider → YouTubeSearch<br/>GET /youtube/v3/search + /videos]
  V -->|SoundCloud| S[SoundCloudSearchClient.page<br/>Tavily /search → oEmbed enrich → prewarm stream]
  L & Y & S --> P[State LiveData → RecyclerView]
  V --> H[SearchHistory: lưu từ khoá theo không gian]
```

- **Đầu vào:** từ khoá, nguồn, token trang tiếp theo.
- **Xử lý:**
  - Local: lọc trên chỉ mục trong bộ nhớ, không gọi mạng.
  - YouTube: Data API v3, `videoCategoryId=10` (âm nhạc), có cache kết quả.
  - SoundCloud: Tavily trả URL `soundcloud.com/...`; `SoundCloudResultNormalizer` chỉ giữ link track public hợp lệ; oEmbed bổ sung tiêu đề và ảnh. Cache trang trong bộ nhớ (lần thứ hai 0 ms).
- **Đầu ra:** danh sách `MusicTrack` hoặc kết quả SoundCloud, hoặc trạng thái lỗi có nút thử lại.
- **Lỗi:** hết quota (YouTube/Tavily), mất mạng, timeout → thông báo tiếng Việt; lỗi một nguồn không ảnh hưởng nguồn khác. Yêu cầu cũ bị huỷ khi người dùng gõ tiếp.

## 4. Phát nhạc theo nguồn

```mermaid
flowchart TB
  T[Người dùng chọn bài] --> K{Nguồn}
  K -->|LOCAL| N1[NativePlayback.play → MediaController.setMediaItems]
  K -->|SOUNDCLOUD| D{Đã tải?<br/>downloads.downloadedSoundCloud}
  D -->|Có| N1
  D -->|Không, Demo| SC[SoundCloudNativeLauncher.play → playNativeItems<br/>MediaItem uri = permalink]
  D -->|Không, Standard| W[Widget foreground debug / mở ngoài]
  K -->|YOUTUBE| YT[YouTubePlayerActivity IFrame<br/>NativePlayback.enterEmbeddedPlayback]
  N1 & SC --> SVC[AudioPlaybackService: ExoPlayer]
  SVC -->|uri SoundCloud| RDS[ResolvingDataSource.resolveStream<br/>→ SoundCloudStream.resolveBlocking<br/>→ Python soundcloud_stream → URL HLS ký, chỉ giữ trong RAM]
```

- **Local:** `content://` từ MediaStore/SAF, phát trực tiếp.
- **SoundCloud native (Demo):**
  - `MediaItem` chỉ chứa permalink. URL HLS ký được resolve ngay trước khi phát, cache trong RAM đến gần hạn.
  - Nhiều yêu cầu cho cùng một bài được gộp thành một lần gọi (TASK 18B).
  - Khi gặp 403 hoặc URL hết hạn: `recoverStream` xoá cache và resolve lại (`forceFresh`).
  - Bài `SNIP` (nghe thử 30 s) hoặc `BLOCK` sẽ bị bỏ qua, kèm lý do bằng tiếng Việt.
- **YouTube:** IFrame chính thức, chỉ phát khi màn hình mở. `PlaybackOwnership` tạm dừng ExoPlayer để không có hai nguồn cùng phát.
- **Hàng đợi trộn nguồn (`MixedQueue.prepare`):** giữ bài Local đọc được; SoundCloud dùng bản tải nếu có, nếu không thì stream native (Demo). Bài không phát native được (YouTube, SoundCloud trên Standard, mất mạng) bị loại khỏi queue và người dùng được báo.
- **Lỗi:** mất mạng → "Mất kết nối hoặc SoundCloud phản hồi chậm"; file local bị xoá → bỏ qua; nguồn không hỗ trợ → thông báo.

## 5. Phát nền và notification

- `AudioPlaybackService` (`MediaSessionService`, `foregroundServiceType="mediaPlayback"`) sở hữu **một** `ExoPlayer` và **một** `MediaSession`. Media3 tự dựng notification và điều khiển lockscreen/tai nghe.
- `AudioAttributes(USAGE_MEDIA)` có audio focus; `setHandleAudioBecomingNoisy(true)` dừng khi rút tai nghe; wake mode `LOCAL`, hoặc `NETWORK` khi stream.
- **Snapshot** (`PlaybackSnapshot`, prefs `native_playback` theo không gian): lưu queue, vị trí, shuffle/repeat định kỳ và khi dừng. Khôi phục ở trạng thái tạm dừng. URL ký không bao giờ được lưu.
- `ListeningTracker` ghi `listening_events` (checkpoint định kỳ). Một event được tính là "qualified" khi nghe ≥ 30 s, hoặc nghe hết bài ngắn hơn 30 s.
- **Lỗi:** UI kết nối lại sau khi process chết; event bị gián đoạn được đóng bằng `closeInterruptedEvents`.

## 6. Tải về, chuyển đổi MP3 và local-first (chỉ Demo)

```mermaid
sequenceDiagram
  participant UI as SoundCloudDownloadAction / OnlineDownloadAction
  participant R as DownloadRepository
  participant S as TransferService (dataSync)
  participant Py as PythonMediaResolver (yt-dlp)
  participant H as AudioDownloadClient
  participant C as AudioConverter + Mp3Encoder
  participant M as DownloadFileStore (MediaStore)
  UI->>R: start(source)
  R->>S: startForegroundService
  S->>Py: resolve (locator có hạn, chỉ trong RAM)
  Py-->>S: ResolvedAudioSource (allowlist)
  S->>H: HTTPS + Range (tiếp tục được), DownloadNetworkPolicy
  H-->>S: file tạm
  S->>C: nếu không phải MP3: MediaCodec → PCM → LAME 192 kbps + ID3
  S->>M: ghi Music/NgheNhac/ (IS_PENDING) → so SHA-256 chống trùng
  M-->>R: COMPLETED, trackKey = LOCAL:content://…
```

- **Trạng thái** (`DownloadTask.state`): `RESOLVING → QUEUED → CONNECTING → DOWNLOADING → VALIDATING → CONVERTING → VALIDATING_OUTPUT → SAVING → COMPLETED`, hoặc `FAILED`/`CANCELLED`.
- **Quyền tải theo nguồn:**
  - SoundCloud: chỉ bản gốc mà uploader cho phép tải (`SoundCloudDirectDescriptor`); không bao giờ ghi lại stream HLS thành file.
  - YouTube: qua `YouTubeDirectDescriptor`, locator hết hạn chỉ giữ trong RAM.
- **Local-first:** khi phát một bài SoundCloud đã tải, `MixedQueue` và `SoundCloudDiscoveryActivity.openPublicLink` chọn file `LOCAL:` trước. Liên kết bài gốc nằm trong `download_tasks.sourceKey`, nên phát offline được.
- **Lỗi:** mất mạng thì có thể thử lại (`retry`, `canRetry`); locator hết hạn thì làm mới bằng identity ổn định (`DownloadSourceRefresh`); file bị xoá ngoài app thì `reconcileFiles` đánh dấu thiếu; huỷ thì dừng an toàn cả encoder native.

## 7. Yêu thích, Playlist, MixedQueue

- **Yêu thích:** `MusicRepository.setFavorite` → `LibraryDao.ensureTrack` (lưu metadata vào `local_tracks`) + `insertFavorite`. Dùng được cho Local và SoundCloud.
- **Playlist** (`PersonalLibrary`):
  - `create`, `edit`, `delete`, `add`, `reorder` (kiểm tra thứ tự mong đợi để tránh ghi đè đồng thời), `remove(entryId)`, `setCover` (JPEG trong `playlist_covers`).
  - Mỗi mục có `entryId` riêng, nên một bài có thể xuất hiện nhiều lần.
- **Phát tất cả / ngẫu nhiên:** `PersonalViewModel.playMixed` → `MixedQueue.prepare` → `NativePlayback.playNativeItems`.
- **Lỗi:** thao tác chạy trên `libraryWorker`; trả `false` nếu playlist đã thay đổi; thông báo khi trong playlist không có bài phát được.

## 8. Lịch sử, Gợi ý, Smart Playlist và Wrapped

```mermaid
flowchart LR
  LT[ListeningTracker] --> EV[(listening_events)]
  LT --> HI[(listening_history)]
  EV --> SR[LibraryDao.statsRows]
  SR --> RE[RecommendationEngine.signals<br/>plays · time · latest]
  RE --> PM[PersonalizationModel<br/>Daily Mix · Nghe nhiều nhất · Lâu chưa nghe · Mới thêm · Yêu thích phát lại]
  SR --> ST[ListeningStatistics → ListeningStatsActivity / WrappedActivity]
```

- **Đầu vào:** chỉ dữ liệu nghe thật trong DB của không gian hiện tại.
- **Xử lý:**
  - `RecommendationEngine` chấm điểm theo số lần nghe, thời lượng và độ gần đây (chuẩn hoá theo giá trị lớn nhất), rồi ghi lý do gợi ý ("Bạn thường nghe bài này").
  - Ứng viên SoundCloud chỉ gồm bài đã nghe, đã yêu thích hoặc có trong playlist.
  - Wrapped tổng hợp theo kỳ (tuần/tháng/năm/tất cả), nhiều trang, có thể lưu thành ảnh chia sẻ.
- **Đầu ra:** danh sách gợi ý có lý do, biểu đồ thống kê, thẻ Wrapped.
- **Lỗi / giới hạn:** chưa đủ dữ liệu thì hiện trạng thái trống có hướng dẫn. YouTube (IFrame) không được ghi nhận thống kê.
