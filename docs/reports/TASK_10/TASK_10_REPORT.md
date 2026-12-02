# TASK 10 – Unified Playback Experience & Stability

Ngày thực hiện: **01/12/2026, Asia/Bangkok**. Các log chính khoảng18:18–18:40; thời điểm kiểm thử nằm trong từng log. Project: F:\NgheNhac, Java/XML, Pixel_4 API37 x86_64/user0.

## Kết quả bàn giao
**Đã triển khai các sửa lỗi playback có bằng chứng; PARTIAL cho toàn bộ phạm vi nghiệm thu PB01–PB35.** Các ca phần cứng, queue lớn và một số luồng UI chưa đủ bằng chứng, được ghi rõ trong matrix; không tuyên bố toàn bộ ứng dụng đã được nghiệm thu trên mọi thiết bị.

| Hạng mục | Kết quả |
|---|---|
| Audit source, ownership/controller/service/queue/snapshot/events | Hoàn thành trong phạm vi source đã đọc |
| Source ownership và stale callback | PASS unit + controlled/device integration |
| Native Mini/Full/Queue và Android media command | PASS các ca đã chạy |
| Queue duplicate entry/reorder/enqueue/seek/speed | PASS; Shuffle/Repeat toàn bộ natural completion còn PARTIAL |
| Snapshot sau force-stop | PASS exact entry/order/modes, sai số vị trí0ms trong ca đo, Pause |
| Live YouTube và SoundCloud | IFrame PLAY sau tap, Widget progress; source roundtrip đã kiểm |
| Offline/loading error | PASS bounded error và không auto resume native |
| Focus/Sleep/AudioFX/Visualizer | Focus và timer PASS trên emulator; effects/UI regression PARTIAL |
| Tai nghe/Bluetooth/noisy/lockscreen từng nút | NOT_TESTED hoặc PARTIAL; không thay bằng mock |
| Demo và Standard | Build/unit/lint PASS; Standard không Python; Demo cài lại |
| Room và dữ liệu người dùng | Schema3/integrity ok, mọi primary key cũ được bảo toàn |

## Baseline trước khi sửa
Đã đọc TASK04 architecture/queue và docs liên quan04–09E, đối chiếu source thay vì coi report cũ là version hiện tại. Inventory tại logs/docs-inventory.json. Room/schema SQL/snapshot được chụp riêng trên máy; raw DB không đưa vào báo cáo.

Git ban đầu có các ZIP report cũ đang bị xóa và docs.rar untracked. Không hoàn tác/xóa các thay đổi ấy. Không có AGENTS.md trong repo được tìm thấy. ADB ban đầu chưa có thiết bị; khởi động cùng Pixel_4 không wipe, giữ userdata.

Baseline:26local tracks,15download records,0favorite,2playlist,22playlist entries,1cover,13history,92listening events,1saved link; Room3/integrityok. testDebugUnitTest chạy PASS trước thay đổi; count XML baseline chưa chụp riêng trước khi overwritten, nên không lấy số09E làm count baseline10. Hash/source/DB summary/snapshot metadata được giữ trong logs.

## Vấn đề phát hiện và nguyên nhân gốc
1. Play Now chọn entry cuối khi cùng object track có nhiều lần xuất hiện: loop ghi đè initialIndex mỗi identity match.
2. Queue reorder với anchor đã mất có index=-1 nhưng chưa được reject sớm.
3. Native projection vẫn có thể thể hiện đang phát/controls của queue cũ khi online giữ quyền.
4. Online source chỉ có cờ owner, chưa có projection/capability chung; callback YouTube document cũ không có session token.
5. Chọn local chủ động khi online đang giữ quyền bị gate chặn chung với các lệnh native khác.
6. Snapshot parse runtime/malformed entry và artwork có query chưa được phòng vệ đầy đủ; restore/event batch có thể đến sau service destroy.
7. Online entry chưa local-first ở một số đường UI, dù nút download đã hỗ trợ.
8. Script build-debug.ps1 có thể dừng khi javac chỉ in warning stderr do ErrorActionPreference=Stop.

## Giải pháp thực tế
- Giữ một ExoPlayer/MediaSession và NativePlayback facade; thêm gate PlaybackOwnership thuần logic owner/source/generation.
- Thêm OnlinePlaybackState readonly từ callback engine; không tạo player/service/MediaSession online hoặc ép online qua ExoPlayer.
- Mask native playing/control khi online active và ẩn Mini native; park queue và không auto resume khi rời online.
- Explicit local Play Now/collection dừng owner online trước; callback owner/document cũ bị loại.
- YouTube document token/video identity và bounded buffering timeout; SoundCloud projection dùng Widget instance/metadata thực.
- Chọn entry trùng đúng lần đầu; reject stale queue anchors; giữ UUID/TrackKey khác vai trò.
- Snapshot giữ version1, thêm guard/artwork filtering/order normalization/read limit; service lifecycle có destroyed guard.
- Local-first ở entry UI dùng output còn tồn tại và callback token; không tải/chuyển đổi tự động.
- Script giữ nguyên warnings nhưng lấy exit code Gradle quyết định thành công, không nâng dependency để che warning.

Không thay Room schema, package/signing/minSdk/AGP/Gradle/Media3; không sửa Python resolver, downloader, MP3 converter hay C++ LAME. Build dirs build-demo/build-standard vẫn tách biệt.

Class/file chính: NativePlayback, PlaybackState, PlaybackOwnership, OnlinePlaybackState, QueueEdit, PlaybackSnapshot, AudioPlaybackService, MainActivity, Ui, YouTubePlayerActivity/youtube-player.html, SoundCloudPlayerActivity/DiscoveryActivity và tools/build-debug.ps1. Danh sách hash-diff tại logs/source-comparison.json.

## Kiểm thử thực hiện mới trong TASK10
- Unit: **66/66 PASS**,0failure/error/skipped ở mỗi profile; Ownership4 + ListeningTracker1 là test mới.
- Native/features/snapshot:5/5 PASS. Online/local-first/converter/playlist regression:4/4 PASS.
- Snapshot restoration:prepare1/1 và verify sau force-stop1/1 PASS; hai phase của một kịch bản.
- Mất mạng trước online load:1/1 PASS.
- Standard:4/4 PASS gồm snapshot, ownership, runtime-disabled và local-first.
- Có lượt online bổ sung đọc content clock trực tiếp từ IFrame hiển thị; xem online-clock-final.log/telemetry.
- Không cộng lượt rerun thành số test độc lập; [TEST_RESULTS](TEST_RESULTS.md) chứa PB01–PB35 và phạm vi từng kết luận.

Native: vị trí tăng khi Home và screen-off; system media pause/play thay trạng thái engine; Full Player recreation giữ entry. Focus transient/permanent không tự resume sau user pause. Sleep Timer pause player thật, Equalizer READY và48signal frames trong lượt đo. Theme Light/Dark/System và các màn lyrics/effects/statistics/personalization/wrapped/download mở được; không suy screen smoke thành mọi CRUD đã được nghiệm thu.

YouTube/SoundCloud live giữ foreground và actual callbacks; không hidden WebView/background bypass. Source switching controlled và live được phân biệt. SoundCloud download vẫn BLOCKED từ trước; không triển khai lại trong task này.

## Build và đo nhẹ
Hai wrapper đã build/cài thực tế:
- Demo: app/build-demo/outputs/apk/debug/app-debug.apk,54.750.547byte (52,21MiB).
- Standard: app/build-standard/outputs/apk/debug/app-debug.apk,12.619.058byte (12,03MiB),0Python entries.
- Lint mỗi profile:0errors/5warnings hiện có.
- Native snapshot force-stop: positionError0ms, controllerReady1565ms một mẫu. Không đo PSS/peak RAM có kiểm soát hoặc tuyên bố tối ưu toàn diện.

## Dữ liệu và phục hồi baseline
Đối chiếu Room trước/sau:
-26local tracks và15download giữ nguyên từng hàng.
-Favorites/playlist/entries/cover/saved links giữ nguyên.
-History13hàng giữ primary key, hai playedAt được cập nhật do nghe thật.
-Listening events92→117 do các thao tác phát kiểm thử; toàn bộ92event cũ nguyên vẹn, xem logs/room-preservation.json.
-Schema SQL không đổi, integrityok.
-Queue test thay timeline có chủ đích; sau test phục hồi nguyên byte native_playback.xml baseline khi app đã stopped. Không reset database hoặc clear app data.

Chỉ cleanup lyrics/preferences/metadata fixture do test tạo, không xóa nhạc người dùng. Raw DB/snapshot bản sao tạm trên host được xóa sau audit. Snapshot baseline hash đối chiếu tại logs/snapshot-handoff.json.

## Các lần thất bại
Giữ log: indentation lint mới, nested main-thread call của harness, null single-video projection mới, ActivityScenario recreate nhầm Activity đang stopped, wrapper native stderr warning. Đã sửa và kiểm lại các phần tương ứng; không xóa test cũ/làm yếu assertion hoặc gắn failure thành PASS.

## Trạng thái cuối
Demo được cài lại để bàn giao. Không cần reset dữ liệu hoặc API key. Không ZIP/release/AAB/commit/push/TASK11.

[Audit](PLAYBACK_SYSTEM_REVIEW.md) · [Architecture](PLAYBACK_ARCHITECTURE.md) · [State/source switching](PLAYBACK_STATE_AND_SOURCE_SWITCHING.md) · [Queue](QUEUE_BEHAVIOR.md) · [Session restoration](SESSION_RESTORATION.md) · [Focus/lifecycle](AUDIO_FOCUS_AND_LIFECYCLE.md) · [Changelog](CHANGELOG.md) · [Known limitations](KNOWN_LIMITATIONS.md) · [User actions](USER_ACTION_REQUIRED.md).

Matrix cuối: 24 PASS, 10 PARTIAL, 1 NOT_TESTED. Không có điện thoại thật hoặc manual acceptance độc lập. Chi tiết còn thiếu giữ nguyên trong matrix, không coi PARTIAL là PASS.

Sau khi mở Main để bàn giao, service ghi lại snapshot nên checksum thay đổi so với bản baseline đã khôi phục khi app dừng. Bước khôi phục trước khi mở app đã được kiểm tra khớp từng byte. Telemetry xác nhận khôi phục đủ 26 mục, skipped=0; MediaSession ở trạng thái Pause. Xem logs/final-device-state.json. Không khẳng định snapshot giữ nguyên từng byte sau khi service ghi lại.
