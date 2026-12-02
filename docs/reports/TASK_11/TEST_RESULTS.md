# Test results

Ngày 01/12/2026. Không sửa code, API key hay dependency.

- Emulator: `emulator-5554 device`; launch qua Android monkey: 1 event injected, package nhận là `com.example.nghenhac`, top resumed `MainActivity`.
- Logcat được lưu từ emulator trong `logs/emulator-smoke-logcat.txt`; ảnh màn hình thật trong `screenshots/emulator-home.png`.
- TASK10 baseline tham chiếu: Demo/Standard build; unit 66/66 mỗi profile; lint 0 lỗi/5 cảnh báo; matrix 24 PASS/10 PARTIAL/1 NOT_TESTED. Xem report TASK10 đính kèm.
- Live playback thực tế tham chiếu TASK10: một video YouTube tăng content clock; SoundCloud widget tiến playback; một video YouTube khác không tăng clock. Không suy ra mọi nội dung hoạt động.
- API live quota không được gọi trong TASK11. Vì vậy Tavily search/YouTube live quota số dư, SoundCloud live API rate headers và hiện trạng credentials chưa được xác nhận.
- Không tạo test fixture/log giả; ảnh lấy trực tiếp từ adb screencap.

Smoke này chứng minh app khởi chạy, không chứng minh mỗi tính năng UI hoàn chỉnh.
