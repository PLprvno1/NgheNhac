# Rà soát tool tải âm thanh Windows

Đã đọc `app.py`, `README.md`, `Cai_dat.bat` và `Mo_ung_dung.bat`. Script cài phụ thuộc dùng Python, yt-dlp, WinGet, Deno và bộ FFmpeg/FFprobe. Tkinter hiển thị UI và chuyển sự kiện từ worker qua queue.

| Thành phần Windows | Cách dùng trên Android |
|---|---|
| `source_url` | Chuyển nguyên tắc một URL ổn định và xác minh host sang `DownloadSourceResolver.validate`. Danh sách Android chấp nhận tệp HTTPS độc lập. |
| `download_audio.progress`, `check_stop`, timeout, retries | `AudioDownloadClient.download` đọc byte thực, tính phần trăm khi có Content-Length, kiểm tra hủy từng block. `DownloadRepository` ghi lần thử, giới hạn 3 lần và giữ nguyên UUID khi thử lại. |
| `TemporaryDirectory` và `save_audio` | Chuyển nghiệp vụ cô lập staging, tránh trùng tên và công bố cuối sang `DownloadFileStore` với cache riêng và MediaStore pending. |
| FFprobe và kiểm tra đầu ra | Android dùng MediaExtractor để đọc audio track MP3 và MediaMetadataRetriever để đọc metadata. FFprobe chỉ dùng trên PC để kiểm tra tệp tham chiếu cho báo cáo. |
| `SingleTrack`, yt-dlp, chọn bestaudio, Deno | Nhánh này lấy dữ liệu riêng của nền tảng. Tích hợp Android hiện dùng tệp độc lập đã cấp quyền. |
| FFmpegExtractAudio, Tkinter, WinGet, BAT, EXE | Thành phần native hoặc dành cho Windows. Không có module Python hay executable Windows được đưa vào ứng dụng. |

Đây là port các nghiệp vụ nhập nguồn, tiến độ, ngắt tác vụ và công bố tệp. `HttpsURLConnection`, MediaStore và Room là phần triển khai Java mới. Tool Windows giữ nguyên và script cài đặt không chạy.

