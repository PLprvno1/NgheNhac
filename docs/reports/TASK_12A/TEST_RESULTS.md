# Test results
Ngày 01/12/2026; emulator-5554 Pixel_4, API37. Kết quả chạy mới của TASK12A.

## Build
- Demo: demo-handoff-build.log, demo-test-handoff-build.log.
- Standard: standard-final-build.log, standard-handoff-build.log.
- Cả hai assembleDebug/assembleDebugAndroidTest, testDebugUnitTest và lintDebug thành công.
- Unit số liệu từ XML được tập hợp vào logs/unit-results.json; lint mỗi profile 0 errors / 5 warnings.
- Thay đổi test cuối là thêm ca offline error/retry cho Demo; không sửa production sau hai final source builds.

## Functional acceptance
- Demo cuối: **12/12 PASS, 178.745s**, logs/demo-acceptance.log. Gồm E2E, race, 5 action tests, 2 recovery, 3 online search/retry.
- Standard: logs/standard-functional.log **8/9 PASS**; lỗi còn lại là automation scroll tới Privacy. Sửa harness dùng vuốt thật và chờ sau Back.
- Standard kiểm tra lại: **3/3 PASS, 55.998s**, logs/standard-recheck.log: Settings + 2 recovery. Không trình bày 9/9 như một lượt chạy duy nhất.
- Trước sửa production: functional-final.log ghi NPE description(null); fix được xác nhận bởi recovery test mới.
- Các flow-first/second/third/fourth là log fail của harness/matcher trước khi sửa. Không xóa hoặc đổi tên thành PASS.

## Playback regression
logs/playback-regression.log được tạo từ lượt mới chạy Task10NativeTest, Task10OnlineTest (task10Online=true), Task10SnapshotTest, Task10FeaturesTest và Task12OfflineOwnershipTest. Không dùng log TASK10 cũ.
Native telemetry mới: background position1034→2154ms; screen-off2540→3489ms. Queue edits/shuffle/repeat/seek/speed/system controls đạt assertions.
YouTube mới tăng content clock1.075s; SoundCloud có PLAY_PROGRESS; YT→SC→YT giữ native queue, callback document cũ bị từ chối. Không khẳng định mọi nội dung đều phát được.

## Data/evidence
- logs/room-preservation.json: kiểm integrity/schema, PK cũ, row counts và fixture remaining.
- logs/handoff.json: đối chiếu APK đang cài với Demo, khôi phục snapshot trước mở Main, số ảnh.
- screenshots/task12a-*.png là ảnh lấy từ UiAutomation trong task; không lấy ảnh cũ để báo kết quả mới.
- Runtime telemetry lọc theo tag; mọi URL trong bản log thu thập được thay bằng [URL omitted].
- Không kiểm thử tải mới; offline sử dụng file thật đang có. Không gọi API hàng loạt hoặc stress test.

## Kết quả bàn giao cuối
Trạng thái toàn bộ matrix: PARTIAL (15 PASS, 4 PARTIAL, 1 NOT_TESTED). E2E local và các action chính đã đạt. Demo functional 12/12; regression playback mới 7/7; unit 66/66 cho mỗi profile, lint 0 lỗi/5 cảnh báo mỗi profile. Standard có lượt 8/9 do harness cuộn Privacy; kiểm tra lại Settings/recovery đạt 3/3. Không gộp thành một lượt 9/9 giả.
Room integrity ok, schema giữ nguyên và toàn bộ PK cũ được bảo toàn. 26 track local, 2 playlist, 22 playlist entries và 15 download tasks giữ nguyên. Listening events 119→163 do phát nhạc thực khi test; 119 event cũ không đổi, 3 timestamp history được cập nhật. Fixture playlist/track còn 0. Snapshot đầu task đã được khôi phục khớp từng byte khi app dừng; sau khi mở Main service có thể ghi lại. Demo đang cài có SHA khớp APK bàn giao, có 11 ảnh TASK12A mới. Xem logs/FINAL_SUMMARY.md.
