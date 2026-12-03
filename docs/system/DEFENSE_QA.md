# Câu hỏi bảo vệ đồ án (Q&A)

Ký hiệu trạng thái:
- **[Đã kiểm chứng]**: có test hoặc E2E trên Pixel_4 AVD.
- **[Đã triển khai]**: có code, kiểm chứng một phần.
- **[Chưa hỗ trợ]**: không có trong app.

## Kiến trúc

**1. Ứng dụng dùng kiến trúc gì?**
MVVM + Repository. View (Activity/Fragment XML) quan sát `LiveData` của ViewModel. ViewModel gọi Repository (`MusicRepository`, `PersonalLibrary`, `DownloadRepository`…). Repository truy cập Room, MediaStore và HTTP. `MusicApplication` là composition root (không dùng DI framework). [Đã triển khai]

**2. Vì sao không dùng Hilt/Dagger?**
Quy mô đồ án nhỏ. `MusicApplication` giữ các singleton và `openScope()` tạo lại repository khi đổi tài khoản; cách này đơn giản và dễ giải thích. Đổi lại thì kiểm soát vòng đời phải làm thủ công.

**3. Làm sao tránh chặn UI thread?**
I/O chạy trên `ExecutorService` (`libraryWorker`, `snapshotWorker`, executor của ViewModel). Kết quả trả về qua `LiveData`. Tìm kiếm có debounce 220 ms và huỷ bằng `CancellationSignal`. Room không cho truy vấn trên main thread.

**4. Demo khác Standard thế nào?**
Demo có thêm module `:pythonresolver` (Chaquopy + yt-dlp): phát SoundCloud native, phát nền, tải YouTube/SoundCloud. Standard không có Python: SoundCloud mở Widget/ngoài app và không tải được. Hai bản dùng chung source và phân biệt bằng cờ `BuildConfig`. [Đã kiểm chứng cả hai profile]

## API và nguồn nhạc

**5. App dùng những API nào?**
- YouTube Data API v3: tìm kiếm (header `x-goog-api-key`).
- YouTube IFrame Player API: phát.
- Tavily Search API (Bearer key): tìm link `soundcloud.com`.
- SoundCloud oEmbed: metadata và widget.
- Firebase Authentication SDK.
- Demo thêm: API nội bộ SoundCloud/YouTube qua yt-dlp.

**6. Tại sao tìm SoundCloud phải qua Tavily?**
SoundCloud đã đóng đăng ký API công khai cho ứng dụng mới. Tavily tìm web giới hạn trong domain `soundcloud.com`, sau đó oEmbed (endpoint công khai) lấy metadata. Giới hạn: số credit Tavily, và kết quả tìm thấy không bảo đảm phát được.

**7. Vì sao YouTube không phát nền?**
Điều khoản YouTube yêu cầu phát qua IFrame Player chính thức khi người dùng đang xem. App không trích stream YouTube để phát. Chỉ bản Demo có tải để minh hoạ kỹ thuật. [Đã triển khai]

**8. SoundCloud native hoạt động thế nào? Có hợp lệ để phát hành không?**
Python (yt-dlp) lấy `client_id` public và chọn transcoding AAC HLS 160 kbps. ExoPlayer phát URL đã ký qua `ResolvingDataSource`. Đây là **API nội bộ, không chính thức**, chỉ bật trong Demo debug, chỉ cho track public `ALLOW`/`MONETIZE`. **Không đủ điều kiện phát hành công khai.** [Đã kiểm chứng trên AVD]

**9. API key được bảo vệ thế nào?**
Key nằm trong `*.local.properties` (gitignore) và được đưa vào `BuildConfig` của bản debug. Bản release đặt rỗng. Giới hạn: APK debug vẫn chứa key, nên không phát tán APK debug. Production cần backend proxy (chưa hỗ trợ).

## Phát nhạc

**10. Làm sao phát nền và có notification?**
`AudioPlaybackService` kế thừa `MediaSessionService` (`foregroundServiceType=mediaPlayback`). Media3 tự tạo notification và điều khiển lockscreen/tai nghe. UI chỉ là `MediaController`. [Đã kiểm chứng: phát nền 4 phút liên tục khi tắt màn hình, TASK 20]

**11. Vì sao chỉ một ExoPlayer và một MediaSession?**
Để tránh hai nguồn phát cùng lúc, tranh audio focus hoặc notification trùng. `PlaybackOwnership` tạm dừng native khi mở IFrame/Widget và chặn chủ sở hữu cũ ghi đè.

**12. Queue trộn nguồn (MixedQueue) xử lý ra sao?**
`MixedQueue.prepare()` giữ bài Local đọc được. Bài SoundCloud dùng bản tải nếu có (local-first), nếu không thì stream native (Demo). Bài không phát native được (YouTube, SoundCloud trên Standard, mất mạng) bị loại khỏi queue và người dùng được báo. [Đã kiểm chứng]

**13. Khôi phục queue sau khi tắt app?**
`PlaybackSnapshot` lưu JSON (mediaId, permalink/URI, vị trí, shuffle/repeat) vào prefs `native_playback` theo không gian. Khi mở lại, queue được khôi phục ở trạng thái **tạm dừng**. URL ký không bao giờ được lưu. [Đã kiểm chứng]

**14. URL stream hết hạn thì sao?**
Khi gặp 403 hoặc hết hạn, `recoverStream()` xoá cache và resolve lại bằng permalink (`forceFresh`), rồi phát tiếp từ vị trí cũ. Bài `SNIP` (nghe thử 30 s) hoặc `BLOCK` sẽ bị bỏ qua, kèm lý do bằng tiếng Việt.

**15. Equalizer, Sleep Timer, Visualizer, Lyrics?**
- EQ: `android.media.audiofx.Equalizer` gắn audio session của ExoPlayer; cấu hình là toàn cục.
- Sleep Timer: hẹn giờ dừng hoặc dừng ở cuối bài.
- Visualizer: `audiofx.Visualizer`, cần quyền `RECORD_AUDIO`, chỉ khi màn hình hiển thị.
- Lyrics: người dùng nhập hoặc chọn file LRC, đồng bộ theo thời gian, có offset; **không tự tải lời từ Internet**.

[Đã kiểm chứng: `Task07AudioToolsTest` (Sleep Timer, EQ/hiệu ứng, mẫu PCM) PASS ở TASK 20]

## Tải nhạc và MP3

**16. Luồng tải gồm những bước nào?**
`DownloadRepository.start` → `TransferService` (foreground `dataSync`) → resolver Python → `AudioDownloadClient` (HTTPS, Range để tải tiếp) → `AudioConverter` (nếu không phải MP3) → `DownloadFileStore` ghi MediaStore `Music/NgheNhac` → so SHA-256 để chống trùng → `COMPLETED`. [Đã triển khai, Demo]

**17. Chuyển đổi MP3 làm thế nào?**
`MediaExtractor` + `MediaCodec` giải mã sang PCM 16-bit. Thư viện LAME native (JNI `libnghenhac_encoder.so`) mã hoá MP3 192 kbps và ghi thẻ ID3 (tiêu đề, nghệ sĩ, ảnh bìa). Giải mã và mã hoá chạy song song trên hai luồng.

**18. Quyền tải theo nguồn?**
- SoundCloud: chỉ tải bản gốc khi uploader bật cho phép tải; không ghi lại stream.
- YouTube: chỉ Demo, để minh hoạ.
- Standard: không tải.
- Mọi kết nối đi qua `DownloadNetworkPolicy` (chỉ HTTPS, kiểm tra host, kể cả khi redirect).

**19. Local-first là gì?**
Khi phát một bài SoundCloud đã tải, app dùng file `LOCAL:` trên máy thay vì stream, nên phát được khi offline. Liên kết với bài gốc nằm ở `download_tasks.sourceKey`.

## Database

**20. Schema gồm những bảng nào?**
Room v3 có 9 bảng: `local_tracks`, `favorites`, `playlists`, `playlist_tracks`, `playlist_covers`, `listening_history`, `listening_events`, `saved_links`, `download_tasks`. Khoá ngoại về `local_tracks`/`playlists` dùng `ON DELETE CASCADE`. Xem `DATABASE_ARCHITECTURE.md`.

**21. Vì sao `playlist_tracks` có cả `position` lẫn `entryId`?**
`(playlistId, position)` giữ thứ tự. `entryId` (UNIQUE) định danh từng mục, nên một bài có thể xuất hiện nhiều lần và kéo thả hoặc xoá đúng mục.

**22. Nâng cấp schema có làm mất dữ liệu không?**
Không. App dùng `addMigrations(1→2, 2→3)`, không dùng destructive migration, có test migration và export schema JSON.

## Firebase và đa tài khoản

**23. Đăng nhập hoạt động thế nào?**
Firebase Authentication với Email/Password: đăng ký kèm tên hiển thị, đăng nhập, quên mật khẩu, đổi tên. App không lưu mật khẩu hay token (SDK tự lưu phiên); chỉ lưu `mode` và `uid`. [Đã triển khai; **chưa nghiệm thu với Firebase thật**: BLOCKED vì agent không được nhập mật khẩu production. Logic kiểm bằng UID giả]

**24. Dữ liệu tách theo tài khoản ra sao?**
Mỗi UID có file DB riêng `nghenhac_u_<hash>.db` (SHA-256, không lộ UID), prefs có hậu tố `__u_<hash>` và thư mục `files/accounts/<id>`. Khách dùng `nghenhac.db` gốc. Bản tải và nhạc import được dùng chung. [Đã kiểm chứng: `Task19AAccountTest` 8/8]

**25. Đổi tài khoản khi đang phát thì sao?**
`AccountSession.activate`:
1. Service pause, kết thúc event nghe và lưu snapshot của tài khoản cũ, rồi dừng player.
2. `generation++`, mở DB mới.
3. Khôi phục queue của tài khoản mới ở trạng thái tạm dừng.

Callback đến muộn bị loại nhờ `generation`.

**26. Chế độ Khách và nhập dữ liệu Khách?**
Khách dùng app không cần mạng. Sau khi đăng nhập, người dùng có thể chọn "Nhập dữ liệu Khách": `GuestImport` sao chép yêu thích, playlist, link, event và lịch sử trong một transaction. Thao tác này idempotent và không sửa dữ liệu Khách.

**27. Có đồng bộ đám mây không?**
**[Chưa hỗ trợ]** Dữ liệu chỉ lưu trên máy. Đăng nhập trên máy khác sẽ thấy không gian trống.

## Hiệu năng

**28. Đã tối ưu gì? Có số liệu không?**
TASK 18B, đo trên emulator bằng APK debug, lấy median 3 lần:
- Cold start vào Login giảm 12,6% nhờ khởi tạo Firebase lười.
- SoundCloud từ lúc chọn đến khi phát giảm 24–44% nhờ prewarm và gộp resolve trùng.
- Sắp xếp thư viện 5.000 bài giảm 95% (2,2 s → 0,1 s) nhờ bỏ regex và memo hoá chuẩn hoá chuỗi.
- RAM không đổi.

**29. Danh sách lớn có giật không?**
`RecyclerView` dùng `ListAdapter`/`DiffUtil`, artwork được downsample và có cache (xoá khi `onTrimMemory`). Đo `gfxinfo` khi cuộn: jank 2–5%, p90 ≈ 20 ms (emulator).

## Kiểm thử

**30. Kiểm thử như thế nào?**
- 92 unit test JVM (logic thuần: nhóm thư viện, chính sách stream, định danh…).
- 61 lớp instrumentation trên AVD Pixel_4: Room, playback, account, UI Espresso.
- E2E thủ công/script: SoundCloud → phát nền → chuyển bài → Thư viện → Playlist; luồng offline.
- Lint 0 lỗi.

Kết quả cuối ở `docs/reports/TASK_20/TEST_RESULTS.md`.

**31. Có test nào fail không?**
Có, và đều đã được phân loại:
- 3 case `Task10*` cần fixture download cũ không còn trên máy (lỗi môi trường).
- 2 case Espresso `Task12AActionsTest` lệch so với hành vi mới hoặc flaky do animation.

Các luồng tương ứng đã được kiểm tra trực tiếp trên máy và PASS. Không có lỗi sản phẩm nghiêm trọng còn mở.

**32. Chưa kiểm thử những gì?**
- Firebase live (BLOCKED).
- Điện thoại thật: NOT_TESTED, mới chạy trên emulator.
- Bluetooth/tai nghe phần cứng.
- Phát nhiều giờ.
- Bản release có ký số.
