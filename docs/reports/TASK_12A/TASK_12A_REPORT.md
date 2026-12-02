# TASK 12A — Functional Completion & End-to-End Testing
Ngày thực hiện: 01/12/2026 (Asia/Bangkok). Java/XML, Room v3, Media3 và ownership giữ nguyên. Tiếp nối matrix TASK12; không dùng kết quả cũ thay nghiệm thu mới.

## Kết quả chính
E2E local chạy bằng Espresso trên emulator: Search thiết bị với tiêu đề file thật → bấm kết quả và đợi player playing → thêm favorite → Favorites → thêm playlist → tạo/đổi tên → thêm 2 bài từ dialog → reorder và kiểm tra entryId trong Room → phát → quay về Library, tìm playlist bằng tên → mở lại/phát đúng entry đầu → xóa bài → xóa playlist → bỏ favorite. Cleanup trong finally chỉ tác động playlist thử có tên TASK12A và favorite mà test đã thêm.

YouTube và SoundCloud search đã được gọi mới từ UI, query Open Goldberg Bach; kết quả được mở qua UI vào đúng nguồn. Đây là test tìm/mở, không tự suy ra live media progress; có bộ regression riêng cho progress/source switching.

Smart Mix: xác nhận danh sách track thật có key duy nhất, refresh, play/shuffle và hộp Save (hủy trước khi ghi). Wrapped: all-time period, trang 1–6, Previous và Replay. History: bấm hàng thật và kiểm tra playback playing. Settings: thao tác các nút và xác nhận Activity đích/Back; phần chưa nghiệm thu được liệt kê trong matrix.

## Lỗi phát hiện và sửa
1. PersonalizationActivity: Play/Shuffle/Save nhận click khi loading hoặc danh sách rỗng, dẫn đến thao tác không phản hồi. Giữ nút nhưng disable theo dữ liệu; enable lại khi có track. Empty Favorite Mix được kiểm tra.
2. PersonalLibrary.description(null) gọi trim và ném NPE. Mô tả là tùy chọn; chuẩn hóa null thành null. Recovery test file thiếu đi qua create này phát hiện lỗi; giữ log trước sửa.
3. Race fix TASK12 được bổ sung probe: chặn library worker bằng latch, stop/start OfflineMusicActivity, xác minh generation thay đổi rồi thả worker. Không mô phỏng âm thanh.

## Source thay đổi
- app/src/main/java/com/example/nghenhac/ui/personal/PersonalizationActivity.java
- app/src/main/java/com/example/nghenhac/data/repository/PersonalLibrary.java
- 4 instrumentation classes Task12AFlowTest, Task12AActionsTest, Task12AOnlineSearchTest, Task12ARecoveryTest.
- Không đổi dependency, schema, API/key, player hoặc runtime resolver.

## Nghiệm thu
Xem [matrix U01–U20](FEATURE_COMPLETENESS_MATRIX.md), [E2E](E2E_TEST_RESULTS.md), [test/build](TEST_RESULTS.md). PASS chỉ áp dụng hành vi được ghi. Không tuyên bố đã bấm mọi menu hoặc mọi biến thể của hệ điều hành.

## Kết quả bàn giao cuối
Trạng thái toàn bộ matrix: PARTIAL (15 PASS, 4 PARTIAL, 1 NOT_TESTED). E2E local và các action chính đã đạt. Demo functional 12/12; regression playback mới 7/7; unit 66/66 cho mỗi profile, lint 0 lỗi/5 cảnh báo mỗi profile. Standard có lượt 8/9 do harness cuộn Privacy; kiểm tra lại Settings/recovery đạt 3/3. Không gộp thành một lượt 9/9 giả.
Room integrity ok, schema giữ nguyên và toàn bộ PK cũ được bảo toàn. 26 track local, 2 playlist, 22 playlist entries và 15 download tasks giữ nguyên. Listening events 119→163 do phát nhạc thực khi test; 119 event cũ không đổi, 3 timestamp history được cập nhật. Fixture playlist/track còn 0. Snapshot đầu task đã được khôi phục khớp từng byte khi app dừng; sau khi mở Main service có thể ghi lại. Demo đang cài có SHA khớp APK bàn giao, có 11 ảnh TASK12A mới. Xem logs/FINAL_SUMMARY.md.
