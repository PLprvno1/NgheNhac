# Tái sử dụng tool Windows
Đã đọc app.py thật và báo cáo04E/07A/07B/09. Tool Windows dùng Python3.14.10, yt-dlp 2026.11.23 trong .venv. Hash app.py và các file gốc được đối chiếu sau triển khai; giữ nguyên. Không chạy BAT/WinGet.

| Nghiệp vụ gốc | Tái sử dụng/điều chỉnh Android |
|---|---|
| source_url chuẩn hóa một nội dung, từ chối playlist | Request pin canonical CCC và authorization reference; Java từ chối nguồn ngoài registry |
| SingleTrack.process_ie_result, chặn playlist/live | SingleCCC trong module Python, chỉ đăng ký CCCIE |
| YoutubeDL options, extraction/exception | extract_info(download=False), logger im lặng, lỗi mã hóa; không trả dictionary thô |
| Chọn bestaudio/best | Bỏ fallback video; ưu tiên MP3 rồi M4A/AAC/OGG/FLAC/WAV HTTPS độc lập |
| Socket timeout/retry |12s mỗi request metadata, không retry metadata; deadline Java40s bỏ kết quả muộn |
| progress_hooks/TemporaryDirectory/save_audio | Không port downloader Python; byte progress, staging, hủy và publish vẫn dùng Java cũ |
| FFmpegExtractAudio/FFprobe/192kbps | Không nhúng; MediaCodec/LAME hiện có xử lý khi cần |

Đây là port có chọn lọc cách dùng API và guard nghiệp vụ, không import app.py vào APK. Tkinter, registry Windows, subprocess, Deno, FFmpeg/FFprobe Windows, cài đặt tự động và updater không được dùng. [API nhúng yt-dlp](https://github.com/yt-dlp/yt-dlp#embedding-yt-dlp)

Lượt HEAD trên PC chỉ chẩn đoán redirect CCC khi sửa validation; không dùng làm descriptor Android. LEVEL 4/5 được xác nhận lại bằng instrumentation gọi Python thật trong Android sau khi harden transport.
