# TASK 13 — Download & Offline Integrity
Ngày: 02/12/2026 (Asia/Bangkok). Baseline TASK12A. Đã đọc báo cáo07B,09A–09E,10,11,12A và source pipeline liên quan.

## Kết luận
Đã triển khai reconciliation và kiểm chứng tải mới HTTPS có quyền trên Android. File mới5.749.748byte,239.569ms,MP3 192kbps/44100Hz/stereo, MediaStore Music/NgheNhac và phát native offline/background/screen-off. Không dùng MP3 của task cũ để báo tải mới.
SoundCloud direct vẫn BLOCKED khi thiếu phương thức/quyền original phù hợp. Không suy kết quả Commons thành khả năng tải từ SoundCloud/YouTube.

## Lỗi và giải pháp
1. Completed chỉ kiểm size/open URI: thêm structural MP3 validation bằng MediaExtractor.
2. missing làm mất URI/TrackKey: giữ identity và cho reconcilable query nhận lại output phục hồi.
3. Startup bỏ sót completed thiếu file: bổ sung reconcile vào recover.
4. Journal TrackKey không khớp URI: chuẩn hóa identity của output hợp lệ, không xóa/di chuyển quan hệ thư viện.
5. Cleanup mọi .part: giới hạn UUID staging; giữ tên lạ trong cache.
6. Failed record không có nguồn retry: bấm row lỗi để dismiss riêng journal; giữ file và toàn bộ metadata/quan hệ library.
7. Callback Manager play nhận record failed: chỉ mở offline khi result vẫn Completed.

Không viết lại converter/player, không đổi Room schema/dependency/SDK/API key. Xem [CHANGELOG](CHANGELOG.md), [architecture](DOWNLOAD_ARCHITECTURE.md), [reconciliation](FILE_RECONCILIATION.md).

## Kiểm chứng mới
- Integrity/recovery/failure/metadata bộ đầu10/10.
- Tải mới thứ hai1/1,54.329s; cancel/retry/duplicate, conversion, MediaStore, offline và MediaSession nền đạt.
- Process-kill: host đợi marker DOWNLOADING4096byte rồi force-stop thật; verify process mới1/1. Database fixture tách riêng.
- Demo offline/playback/converter/E2E regression11/11.
- Standard instrumentation10/10, gồm local-first file mới không Python và E2E playlist/favorite.
- Lượt Demo cuối sau repairIdentity có1 lỗi matcher chờ menu async trong E2E; giữ log và kiểm tra lại bằng bounded visible-menu wait. Kết quả cuối xem TEST_RESULTS, không đổi lỗi này thành PASS trong log cũ.
- Build/unit/lint mỗi profile chạy lại; số đếm XML, data preservation và SHA APK trong logs.

## Phạm vi và giới hạn
PASS chỉ cho các ca có bằng chứng. Missing URI/corruption dùng fixture; permission revoke SAF thật và mọi thời điểm publication crash chưa thử. Reconciliation không full-file decode/hash mỗi lần, và không atomic với thay đổi file ngoài ứng dụng. Tải lại không Range resume. Không tự nhận biết file chuyển sang URI hoàn toàn khác chỉ qua tên bài.

## Evidence
[TEST_RESULTS](TEST_RESULTS.md), [capability matrix](DOWNLOAD_CAPABILITY_MATRIX.md), [limitations](KNOWN_LIMITATIONS.md), logs và screenshots. Lượt đầu tải thành công tới foreground offline nhưng assertion background đọc UI disconnected bị FAIL; giữ ảnh/log riêng. Lượt sau dùng nguồn CC0 khác, assert journal mới và kiểm background qua hệ thống.

Dừng tại TASK13; không commit/push, không release/AAB/ZIP hay TASK14.

## Bàn giao cuối
Nghiệm thu PASS cho các luồng HTTPS→MP3→offline và recovery đã kiểm chứng; SoundCloud direct BLOCKED, SAF revoke/di chuyển sang URI mới NOT_TESTED. Các giới hạn structural validation được ghi rõ, không cam kết atomic/full-frame integrity.
Unit: 66/66 mỗi profile, không skip/fail/error; lint: 0 lỗi/5 cảnh báo mỗi profile. Standard mới 10/10; Demo hồi quy 11/11; lượt cuối Demo 7/8 do menu async, kiểm tra lại E2E 2/2 và online playback 1/1 đều đạt. Không gộp các lượt để tạo số PASS giả.
Room integrity ok, schema không đổi, toàn bộ PK cũ giữ nguyên: 26 track local cũ, 15 download cũ, 2 playlist và 22 entry đều không đổi. Có 2 track/download mới (cả hai file CC0 được giữ), history 13→15, events 163→189; toàn bộ 163 event cũ giữ nguyên, 3 timestamp history cũ cập nhật do phát thực. Fixture playlist/track/download còn 0, database process fixture đã xóa, staging rỗng.
Snapshot đầu task được khôi phục khớp từng byte khi app dừng; service có thể ghi lại sau khi mở Main. Demo đã cài, SHA khớp APK bàn giao. Có 13 ảnh thật. Xem logs/room-preservation.json, fixture-cleanup.json, handoff.json, unit-results.json.
