# Rà mã nguồn tool Windows

Thư mục có sẵn tại `F:\NgheNhac\Tai_am_thanh_Windows`. Đã đọc `app.py`, `README.md`, `Cai_dat.bat`, `Mo_ung_dung.bat` và extractor CCC trong bản yt-dlp cài sẵn. Smoke test dùng Python 3.14.10 và yt-dlp 2026.11.23 từ `.venv` của tool. Không chạy script cài đặt.

| Thành phần | Mã hiện có và kết luận |
|---|---|
| Chuẩn hóa nguồn | `source_url` (`app.py:31`) nhận một video YouTube hoặc track SoundCloud, kiểm tra host và ID. Mẫu kiểm tra đầu vào và từ chối playlist hữu ích cho resolver. URL hợp lệ về cú pháp còn cần quyết định quyền truy cập theo nguồn. |
| Discovery và stream resolution | `download_audio` (`app.py:176`) dùng `YoutubeDL`. Phép thử tách được `extract_info(..., download=False)` khỏi download. Kết quả gồm metadata và format đã chọn. Chỉ chuyển các trường cần thiết sang descriptor, không serialize toàn bộ kết quả hoặc log URL. [API nhúng yt-dlp](https://github.com/yt-dlp/yt-dlp#extracting-information) |
| Chọn format | Windows dùng `bestaudio[ext=m4a]/bestaudio/best` hoặc `bestaudio/best` ở dòng 226. Nhánh `best` có thể chọn video kèm audio và phù hợp với workflow chuyển đổi file. Với native streaming audio-only phải lọc bỏ format có video và kiểm tra protocol, codec cùng container. |
| Download và hậu kỳ | `download=True` ở dòng 249 tải vào thư mục tạm. `FFmpegExtractAudio`, FFprobe, progress hooks và `save_audio` phục vụ workflow file. Phép thử không cài hoặc gọi postprocessor. |
| Runtime | Script cài `yt-dlp[default]` và dùng WinGet để tìm FFmpeg/Deno. Deno phục vụ phần xử lý JavaScript phụ thuộc nguồn YouTube. Bài thử CCC chạy không cần Deno, FFmpeg, FFprobe hoặc Tkinter. [Dependency EJS của yt-dlp](https://github.com/yt-dlp/yt-dlp/wiki/EJS) |

Tool Windows giữ thông báo từ upstream để hiển thị chi tiết lỗi. Khi dùng như resolver, nên trả mã lỗi và các trường tối thiểu để tránh đưa địa chỉ phát, cookie hoặc token vào log. Quyền tham khảo mã tool do chủ dự án xác nhận.
