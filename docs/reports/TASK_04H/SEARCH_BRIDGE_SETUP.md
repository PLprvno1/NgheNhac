# Chạy bridge khi demo

1. Mở Emulator và chạy bản debug của NgheNhac.
2. Chạy `F:\NgheNhac\tools\soundcloud_search_bridge\start_search_bridge.bat`.
3. Nếu có nhiều Emulator, chạy với `-Serial emulator-5554` hoặc serial Pixel_4 đang dùng.
4. Giữ cửa sổ bridge mở trong buổi demo. Vào **Tìm kiếm → SoundCloud**, gõ tên bài và bấm **Tìm kiếm**.
5. Chọn kết quả và bấm **Phát**. Nút Back quay lại danh sách trước đó.

Script dùng Python hiện có, tìm ADB từ PATH, biến Android SDK hoặc local.properties rồi thiết lập `adb reverse tcp:8766 tcp:8766`. `GET http://127.0.0.1:8766/health` xác nhận tiến trình. Cổng 8765 của fixture giữ riêng.

Khóa đã có trong cấu hình cục bộ được Git bỏ qua. Bridge có thể đọc biến môi trường `TAVILY_API_KEY` hoặc file `.env` cùng thư mục. Bản debug chỉ cho phép HTTP loopback theo cấu hình đã có. Bridge không cần cloud hosting, Windows Service hoặc mở firewall.
