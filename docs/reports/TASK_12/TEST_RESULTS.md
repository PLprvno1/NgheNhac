# Test results
Ngày 01/12/2026. Tất cả kết quả dưới đây chạy mới trong TASK12.
- Demo: assembleDebug, assembleDebugAndroidTest, testDebugUnitTest, lintDebug thành công — logs/demo-final-build.log.
- Standard: cùng tasks, -PdemoDownloads=false — logs/standard-build.log.
- Lint mỗi profile: 0 errors, 5 warnings hiện hữu.
- Demo instrumentation: 7 tests OK, 112.23s — logs/demo-instrumentation.log.
- Standard instrumentation: 5 tests OK, 3.192s — logs/standard-instrumentation.log.
- Lượt compile đầu lỗi tên method trong test mới; đã sửa sang enterEmbeddedPlayback/leaveEmbeddedPlayback và build lại thành công. Log lỗi giữ ở demo-build.log.
- Navigation thực: bấm 4 tab qua UI hierarchy/bounds bằng adb; logs/ui-navigation.json, 4 hierarchy XML và screenshot PNG.
- Không gọi API hàng loạt, không tải mới, không stress test.
- Test Task12Ownership được tăng chặt assertion: phải có mini native hiện trước khi chuyển ownership. Kết quả lượt chặt hơn được ghi ở ownership-final.log nếu có; không suy diễn từ lượt cũ.
- Không dùng test task cũ làm kết quả mới: các class Task09/10 được chạy lại thực sự trong các log task12.

Final verification: Demo/Standard unit 66/66 each; ownership-final 1/1 PASS (2.59s). Room integrity ok; all original PK preserved; listening_events 117 -> 119. See logs/handoff-summary.md and room-preservation.json. Demo reinstalled and Main launched.
