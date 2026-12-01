# Tải âm thanh từ YouTube và SoundCloud

Ứng dụng chạy trên Windows 10 hoặc 11 (64 bit) và lưu từng video YouTube hoặc bài nhạc SoundCloud thành tệp **MP3** hoặc **M4A**. Hãy dùng với nội dung bạn được phép tải theo điều khoản của nguồn.

## Mở ứng dụng

1. Giải nén toàn bộ tệp ZIP vào một thư mục trên máy.
2. Mở thư mục đã giải nén và nhấp đúp vào `Mo_ung_dung.bat`. Lần chạy đầu cần kết nối Internet để cài Python nếu thiếu, yt-dlp, FFmpeg và Deno. Giữ cửa sổ cài đặt mở đến khi giao diện xuất hiện.
3. Dán liên kết của một video hoặc bài nhạc, chọn **MP3** hoặc **M4A**, rồi bấm **Tải âm thanh**. Chọn thư mục trong hộp thoại **Chọn thư mục lưu âm thanh** và xác nhận để bắt đầu tải.
4. Khi ứng dụng báo **Đã lưu**, bấm **Mở thư mục** để tìm tệp. Tệp trùng tên được thêm số thứ tự, ví dụ `(2)`.

Để dùng thư mục đang hiển thị cho nhiều lượt tải, bỏ chọn **Hỏi nơi lưu mỗi lần tải**. Bạn có thể đổi nơi lưu bằng nút **Chọn thư mục…**. Thư mục mặc định là `Downloads\AmThanh` trong thư mục người dùng Windows.

Nếu bạn đã cài bản trước, đóng ứng dụng và cửa sổ cài đặt, rồi giải nén ZIP mới vào thư mục ứng dụng cũ. Chọn thay các tệp trùng tên và mở lại `Mo_ung_dung.bat`. Thư mục `.venv` đã tạo sẽ được dùng lại.

MP3 tương thích với nhiều thiết bị. M4A ưu tiên luồng M4A có sẵn và chuyển đổi khi cần.

## Khi gặp lỗi

- Nếu thấy thông báo thiếu **WinGet**, cài hoặc cập nhật [App Installer](https://apps.microsoft.com/detail/9nblggh4nns1) trong Microsoft Store, rồi mở lại ứng dụng.
- Nếu WinGet báo cài thành công nhưng bộ cài vẫn báo thiếu FFmpeg hoặc Deno, đóng cửa sổ Windows Terminal rồi mở lại `Mo_ung_dung.bat` từ File Explorer.
- Nếu liên kết trước đây dùng được nhưng giờ báo lỗi, chạy `Cai_dat.bat` để cập nhật yt-dlp rồi thử lại. Nút **Chi tiết lỗi** hiển thị thông báo từ nguồn.
- Với playlist, hãy mở riêng video hoặc bài muốn lưu và sao chép liên kết của mục đó. Với video riêng tư hoặc bị giới hạn, kiểm tra xem bạn có mở được nội dung từ nguồn hay không.
- Nếu máy đã có Python nhưng WinGet chưa tìm thấy FFmpeg hoặc Deno, bạn có thể đặt `ffmpeg.exe`, `ffprobe.exe` và `deno.exe` vào thư mục `bin` cạnh `app.py` rồi chạy lại `Cai_dat.bat`.

Tài liệu của các công cụ [yt-dlp](https://github.com/yt-dlp/yt-dlp), [FFmpeg](https://ffmpeg.org/download.html) và [Deno](https://docs.deno.com/runtime/getting_started/installation/).
