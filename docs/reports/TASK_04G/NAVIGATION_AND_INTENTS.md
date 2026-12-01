# Navigation và Android Intent

- Trang chủ → **SoundCloud** → Discovery → card nhạc, playlist hoặc nhập URL.
- Android Sharesheet hiện **SoundCloud trong NgheNhac** cho loại `text/plain`. Activity nhận chia sẻ kiểm tra action, MIME và nội dung. Nó chuyển đúng một liên kết hợp lệ sang Discovery rồi kết thúc. Share vào phiên có sẵn đưa Discovery lên stack ngắn gọn, sau đó mở bài mới trong debug.
- Bản debug mở player riêng, hiển thị **Đã nhận liên kết chia sẻ** và chờ thao tác phát. Luồng phân phối điền URL trong Discovery, chờ nút Mở liên kết để mở SoundCloud.
- Có thể bấm **Dán** để lấy nội dung clipboard trong foreground. Trình xử lý chỉ nhận URL HTTPS công khai thuộc SoundCloud, loại bỏ các tham số tracking nhận dạng được và loại token riêng tư, profile, link nhiều nghĩa, host ngoài danh sách.
- Redirect rút gọn chỉ dùng `on.soundcloud.com`. Mỗi bước HEAD tắt redirect tự động, kiểm tra đích xác thực và có giới hạn ba bước. Kết quả cuối chỉ là permalink track hoặc playlist.
- Nút **Chia sẻ liên kết** dùng ACTION_SEND với permalink đã chuẩn hóa qua chooser. Trình phát chỉ được mở qua Intent nội bộ.
