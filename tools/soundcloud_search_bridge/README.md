# Bridge tìm kiếm SoundCloud cho NgheNhac

Bridge chạy Python 3.10 trở lên với thư viện chuẩn. Cấu hình có sẵn dùng biến môi trường `TAVILY_API_KEY` hoặc file `.env` cục bộ được Git bỏ qua. File `.env.example` chỉ mô tả tên cấu hình.

Bật Emulator và chạy `start_search_bridge.bat`. Nếu có nhiều Emulator, truyền `-Serial emulator-5554` theo serial của thiết bị cần demo. Giữ cửa sổ bridge mở. Vào **Tìm kiếm → SoundCloud** trong bản debug và bấm nút tìm hoặc IME Search. Chọn kết quả rồi bấm **Phát** trong Widget.

`GET /health` xác nhận tiến trình đang chạy. `POST /api/soundcloud/search` nhận JSON với `query` và `limit`, tối đa 20. Bridge chỉ lắng nghe `127.0.0.1:8766`. ADB reverse nối loopback của Emulator với PC. Tavily chỉ chạy gói Researcher miễn phí và kiểu basic.
