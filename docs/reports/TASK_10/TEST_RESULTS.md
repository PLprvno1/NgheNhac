# TASK10 – kết quả và acceptance matrix

Ngày01/12/2026; Pixel_4 API37 x86_64, user0. PASS chỉ trong phạm vi ghi ở từng dòng; PARTIAL không được suy thành nghiệm thu đầy đủ mọi thiết bị.

## Build và số test
Baseline testDebugUnitTest chạy thành công trước thay đổi; log baseline-unit.log được giữ. Chưa chụp riêng count XML tại baseline trước khi kết quả bị ghi đè, nên không lấy con số09E làm count nghiệm thu baseline10.
Demo và Standard cuối: **66/66 unit PASS**,0failure/error/skipped mỗi profile, đọc từ XML trong logs/unit-summary.json. Thêm5test (Ownership4, ListeningTracker1).

Các lượt chính:
- Native/features/snapshot cuối:5/5PASS,41,777s.
- Online regression cuối:4/4PASS,24,436s: live source, local-first, MP3 metadata/converter và playlist.
- Restoration:prepare1/1PASS, verify sau force-stop1/1PASS; đây là2phase của1kịch bản, không2lượt khôi phục độc lập.
- Mất mạng online:1/1PASS,17,366s.
- Standard:4/4PASS,8,733s trong standard-tests.log.
Không cộng các rerun hoặc test09E được gọi lại thành số ca mới độc lập.

## Matrix PB01–PB35
| ID | Điều kiện và bước thực hiện | Mong đợi | Kết quả thực tế | Trạng thái | Evidence và giới hạn |
|---|---|---|---|---|---|
| PB01 | File thư viện có thật; phát collection qua facade | Đúng bài và native phát | File thật phát được; chưa nhấn từng đường Library | PARTIAL | native-features-final.log; chưa nghiệm thu mọi entry UI |
| PB02 | Mở Mini/Full Player, đóng và recreate Full | Cùng entry và trạng thái | Identity khớp, ảnh Mini/Full và recreation đạt | PASS | NATIVE/RECREATE; ảnh01/02 |
| PB03 | Gửi media_session pause/play khi native active | Engine nhận system command | Pause/play thật, notification tồn tại | PASS | NATIVE; ảnh06; chưa nhấn từng nút notification |
| PB04 | Đưa native đang phát về Home | Vị trí tiếp tục tăng | 833→1936ms | PASS | NATIVE telemetry |
| PB05 | Tắt màn hình khi native đang phát | Tiếp tục phát | 2160→3189ms | PASS | NATIVE; emulator |
| PB06 | Seek5000ms, Next và Previous | Đúng UUID và vị trí | Assertions đạt | PASS | Task10NativeTest |
| PB07 | Play Next và Add khi đang phát | Thêm entry, giữ current | Size3→4→5; ID riêng | PASS | Task10NativeTest |
| PB08 | Reorder các mục upcoming khi đang phát | Giữ current và vị trí | Giữ entry, sai lệch dưới2s | PASS | Task10NativeTest; stale anchor chỉ kiểm source guard |
| PB09 | Bật rồi tắt Shuffle | Flag và thứ tự nhất quán | UI/flag/current đạt; chưa exhaustive permutation | PARTIAL | Ảnh04; native test |
| PB10 | Cycle Off/All/One | Đúng ba mode | Mode và UI đạt; chưa chờ kết thúc tự nhiên mọi mode | PARTIAL | Ảnh05 |
| PB11 | Queue A,B,A dùng cùng object | Mỗi lần xuất hiện có UUID riêng | Chọn lần đầu; hai A có ID khác | PASS | Task10NativeTest |
| PB12 | Lưu queue3entry, vị trí12345ms và modes | Khôi phục đúng entry/order/position | Sai số0ms, Shuffle/Repeat khớp | PASS | restore-prepare/verify.log |
| PB13 | Force-stop giữa hai phase kiểm thử | Process mới khôi phục Pause | Không autoplay; controller ready1565ms | PASS | restore-verify.log; không LMK/reboot |
| PB14 | Snapshot riêng có URI mất, current mất | Bỏ mục lỗi và chọn mục hợp lệ | Skipped1, current mất→position0, không crash | PASS | Task10SnapshotTest; controlled |
| PB15 | Native→YouTube visible, chạm IFrame | Native park; YouTube phát | State1, content time1,44s tr?n87FGM0_3QZE | PASS | online-regression-final.log; demo-logcat.log; ảnh09 |
| PB16 | Widget phát trong khi native được park | Native không phát cùng | SC progress thật sau khi đi qua YouTube | PARTIAL | Chưa live local→SC trực tiếp riêng |
| PB17 | Rời YouTube về native; chọn local chủ động | Không auto resume; chọn local được | Live parked và controlled takeover đạt | PARTIAL | Chưa live YT→local đang phát riêng |
| PB18 | Widget rời foreground rồi về native | Unmount, không auto resume | Live unmount và controlled local đạt | PARTIAL | LIVE_SOURCE/SOURCE_COORD |
| PB19 | YouTube→SoundCloud→YouTube | Owner đúng, không hai engine chơi | YouTube PLAY, SC progress, roundtrip đạt | PASS | LIVE_SOURCE; ảnh09/10 |
| PB20 | Vài lượt đổi owner liên tiếp | Idempotent, stale leave bị loại | Controlled owner chain đạt | PARTIAL | Không stress hoặc rapid multitap UI diện rộng |
| PB21 | Gửi owner/token và title document cũ | Không ghi đè source mới | Callback false/title cũ không đổi state | PASS | Ownership unit/LIVE_SOURCE |
| PB22 | File đã tải; tắt WiFi/mobile và nhấn nút tải | Mở native offline | Không cần IFrame hay Python | PASS | Task09ELocalFirstTest chạy mới; Standard tests |
| PB23 | Android transient/permanent focus, user pause | Pause, không resume sai | Assertions đạt trên emulator | PASS | FOCUS telemetry; chưa thiết bị thật |
| PB24 | Rút tai nghe/ACTION_AUDIO_BECOMING_NOISY | Không phát loa ngoài bất ngờ | Chỉ rà setHandleAudioBecomingNoisy=true | NOT_TESTED | Cần delivery hoặc physical route; không mock PASS |
| PB25 | Bluetooth và headset media button | System controls đúng | media_session route đạt; phần cứng chưa kiểm | PARTIAL | NATIVE; Bluetooth/headset NOT_TESTED |
| PB26 | Recreate Full Player | Giữ UUID, không tự phát | Assertions đạt | PASS | RECREATE; chưa mọi orientation |
| PB27 | Tắt mạng trước khi load YouTube | Lỗi có thời hạn, không kẹt loading | ERROR trong23s, không auto resume, nhả source khi đóng | PASS | offline-online.log; ảnh12; chưa midstreamSC |
| PB28 | Sleep Timer400ms khi native phát | Pause thật và clear timer | Assertions đạt | PASS | FOCUS; chưa rerun end-of-track |
| PB29 | Mở Lyrics/EQ/Visualizer; LRC offset riêng; signal | Màn dùng được và có capture | EQ READY,48frames, offset500ms | PARTIAL | Chưa đo mọi band/lyric highlight |
| PB30 | Đổi tốc độ1.5x rồi1x | Player parameters đúng | State.speed khớp | PASS | Task10NativeTest; không benchmark content clock |
| PB31 | Lặp observe, chuyển màn, pause/buffer | Không trùng event hoặc tính pause | Unit đạt; service events thật tồn tại | PARTIAL | Chưa SQL dedup mọi đường UI |
| PB32 | Light/Dark/System | Màn mở với theme tương ứng | Smoke3mode, ảnh mới, phục hồi preference cũ | PASS | FEATURE_SMOKE; ảnh13/14/16 |
| PB33 | Manager, offline library, converter, local-first | Không regression | Màn mở; MP3 byte/metadata/artwork conversion đạt | PASS | online-regression-final.log; không tải mới09E |
| PB34 | Wrapper Demo/Standard, unit/lint/runtime | Hai profile build, Standard không Python | Kết quả cuối trong logs/metrics | PASS | Build logs, standard-tests.log |
| PB35 | So DB/PK/schema/snapshot baseline | Không mất dữ liệu cũ | Collector đối chiếu và phục hồi baseline snapshot | PASS | room-preservation.json/snapshot-handoff.json |

## Phân biệt evidence
- Unit: logic ownership/listening/queue controls/parser/domain tests chạy Gradle.
- Controlled instrumentation: snapshot test preferences riêng, ownership callback injections, lyrics testkey riêng, metadata test in-memory Room.
- Device integration: native file thật, service/controller/media_session, focus, sleep, screenoff/recreate.
- Live online: IFrame visible tap PLAY; Widget thật progress và playlist thật.
- Manual UI: không có vòng nghiệm thu thủ công độc lập toàn35case; screenshots automation không thay hardware.
- Physical device: NOT_TESTED; không có điện thoại thật trong ADB.

## Thất bại và sửa
Giữ lint-first-failure.log (indentation mới, đã thêm braces); native-first-failure.log (nested runOnMainSync trong harness); playback-second-failure.log (null singlevideo projection mới và phát hiện currententryduplicate); recreation-harness-failure.log (recreate originalMainđangSTOPPED sau mởMainmới). Đã sửa và chạy lại đạt; không làm yếu assertion hayxóatestcũ.
Không dùng kết quả task trước làm PASS TASK10. Có tests mang tên09E/09D được chạy mới; kết quả ởlogTASK10.

## Dữ liệu/hiệu năng
Room/schema/PK/snapshot/changedrows ởlogs. Snapshotforce-stop sai số0ms/controller ready1565ms là một mẫu, không tuyênbốtốiưutoàn diện. Không đoPSSbefore/after cókiểmsoát trongTASK10; APKsize chỉ artifact, không benchmark. Queue hàngnghìnmục/heapleak/peakRAM chưađo.

Video ??u c? PLAY event nh?ng time kh?ng t?ng kh?ng ???c coi l? PASS playback ??y ??. Ch?a c? b?ng ch?ng x?c ??nh CDN, m?ng hay d?ch v? l? nguy?n nh?n; kh?ng g?n th?nh access denial ho?c s?a resolver ?? n?. Test m?c ??nh cu?i d?ng video CC0 ?? x?c nh?n clock ch?y, assertion clock v?n ???c gi?.
