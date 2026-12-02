# Test results
Ngày02/12/2026. Pixel_4 API37 x86_64, emulator-5554, dữ liệu Owner giữ nguyên. Kết quả mới, không dùng PASS task cũ thay chạy lại.

| Ca | Expected / Actual | Status | Evidence |
|---|---|---|---|
| New permitted HTTPS download | Chưa có sourceKey trước start; attempts2 sau cancel/retry; output mới5.749.748byte | PASS | live-download-final.log, live.json |
| Original live attempt | Download/conversion/MediaStore/foreground offline đã qua; assert background sai UI projection | FAIL lượt đầu | live-download.log, first-* ảnh; không xóa log |
| Progress | Chuyển mã theo media timestamps, ảnh71% ở lượt đầu | PASS phạm vi | conversion-progress.png; states trong live.json |
| Cancel/retry/duplicate | Hủy lượt1, dọn stage, retry2 lần liên tiếp nhưng journal attempts2; start duplicate không tạo output mới | PASS | Task13LiveTest assertions |
| MP3 validation | Audio/mpeg,duration>0,MediaStore pending0,size/path đúng | PASS | LiveTest, ffprobe-new-output.json |
| Bitrate/metadata live | MP3 192000bit/s,44100Hz,2ch,title; không invent artist/artwork | PASS có giới hạn | ffprobe-new-output.json; host chỉ kiểm file sau Android |
| Corruption same-size | Không còn Completed; file không bị tự xóa; giữ URI/TrackKey | PASS | Task13IntegrityTest |
| Repair + journal identity | Byte gốc phục hồi → Completed, completedAt giữ; TrackKey sai sửa theo URI | PASS | standard-instrumentation + demo-final-regression |
| Missing URI/startup | Completed không đọc được → FAILED/missing | PASS | IntegrityTest |
| Safe staging cleanup | UUID .part bị dọn, tên khác giữ | PASS | IntegrityTest + Task09ERecoveryTest |
| Failed record UI | Bấm row→dismiss, row biến mất, file fixture còn nguyên | PASS | Task13ManagedUiTest,05-dismissed.png |
| Network/timeout/storage | Offline radio thật; timeout/ENOSPC sau partial write được inject qua transfer pipeline, stage rollback | PASS controlled | integrity-regression.log,standard-instrumentation.log |
| Conversion failure/cancel | Input gốc còn, output/stage dọn; invalid input không Completed | PASS | Task09EFailureTest + Task07BConversionTest chạy mới |
| Metadata/artwork/original MP3 | Tags và embedded art giữ; MP3 gốc byte-identical; content dedup reuse URI | PASS fixture | Task09EMetadataTest chạy mới |
| Process death | Force-stop thật ở DOWNLOADING, persistent fixture DB, lần mở mới FAILED/interrupted, stage removed | PASS scoped | process-host.json,process-prepare.log,process-verify.log |
| Expired/stale resolver | Expired descriptor unit validation; late callback/deadline và cancelled nonce không submit lại | PASS controlled | unit XML + DeadlineTest + RecoveryTest chạy mới |
| New-file local-first | Tắt mạng, file TASK13 mới mở native; Python isStarted=false | PASS Demo/Standard | OfflineTest, screenshots/offline-* |
| YouTube entry local-first | Entry đã tải mở offline qua nút Download, không IFrame identity | PASS regression | Task09ELocalFirstTest chạy mới; không phải tải mới |
| Native playback/queue | Seek/next/shuffle/repeat/duplicates/source ownership/background/controller | PASS regression | Task10NativeTest chạy mới |
| Playlist/favorite | Local E2E create/rename/add/reorder/reopen/play/remove/delete và favorite sync | PASS Standard; Demo recheck | FlowTest chạy mới; xem e2e-recheck.log |
| Real SAF revoke/new-URI move | Chưa thao tác với grant thật/người dùng | NOT_TESTED | Không dùng missing URI giả làm revoke thật |
| SoundCloud original download | Không có phương thức phù hợp/cấp quyền mới | BLOCKED | Giữ giới hạn09D/E, không báo HTTPS thay thế thành SoundCloud PASS |

## Các lượt chạy
- integrity-regression.log:10/10 PASS,23.43s.
- live-download-final.log:1/1 PASS,54.329s.
- process-verify.log:1/1 PASS; prepare bị kill có chủ đích, không tính là một JUnit PASS.
- demo-offline-playback-regression.log:11/11 PASS,62.337s.
- standard-instrumentation.log:10/10 PASS,71.655s.
- demo-final-regression.log:7/8 PASS; menu async chưa visible tại label action. Test harness được sửa chờ visible tối đa5s, giữ assertion/CRUD. Không báo file log này8/8.
- e2e-recheck.log,online-playback-regression.log: kết quả cuối ghi riêng sau chạy.

## Build và bảo toàn
Demo/Standard assembleDebug,assembleDebugAndroidTest,testDebugUnitTest,lintDebug. Xem demo-handoff-build.log và standard-final-build.log; unit-results.json là count từ XML, không suy từ report cũ. Room trước/sau, old PK, schema, fixture cleanup và snapshot/APK có file riêng. Logs PowerShell được đổi encoding sang UTF-8 nếu cần, không đổi nội dung phép thử.

## Bàn giao cuối
Nghiệm thu PASS cho các luồng HTTPS→MP3→offline và recovery đã kiểm chứng; SoundCloud direct BLOCKED, SAF revoke/di chuyển sang URI mới NOT_TESTED. Các giới hạn structural validation được ghi rõ, không cam kết atomic/full-frame integrity.
Unit: 66/66 mỗi profile, không skip/fail/error; lint: 0 lỗi/5 cảnh báo mỗi profile. Standard mới 10/10; Demo hồi quy 11/11; lượt cuối Demo 7/8 do menu async, kiểm tra lại E2E 2/2 và online playback 1/1 đều đạt. Không gộp các lượt để tạo số PASS giả.
Room integrity ok, schema không đổi, toàn bộ PK cũ giữ nguyên: 26 track local cũ, 15 download cũ, 2 playlist và 22 entry đều không đổi. Có 2 track/download mới (cả hai file CC0 được giữ), history 13→15, events 163→189; toàn bộ 163 event cũ giữ nguyên, 3 timestamp history cũ cập nhật do phát thực. Fixture playlist/track/download còn 0, database process fixture đã xóa, staging rỗng.
Snapshot đầu task được khôi phục khớp từng byte khi app dừng; service có thể ghi lại sau khi mở Main. Demo đã cài, SHA khớp APK bàn giao. Có 13 ảnh thật. Xem logs/room-preservation.json, fixture-cleanup.json, handoff.json, unit-results.json.
