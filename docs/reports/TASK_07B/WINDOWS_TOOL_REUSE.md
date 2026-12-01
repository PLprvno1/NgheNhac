# Tái sử dụng tool Windows

`Tai_am_thanh_Windows/app.py` dùng `FFmpegExtractAudio` với preferredquality 192 sau khi yt-dlp tải một mục. Nghiệp vụ output duy nhất, staging bằng TemporaryDirectory, cancellation, kiểm tra output và công bố tên tránh trùng được áp dụng trong DownloadRepository và DownloadFileStore hiện có. TASK 07B port thêm nhánh chuyển mã thật với chuẩn 192 kbps, đọc và ghi tag, hủy giữa các block PCM và xác minh đầu ra.

| Thành phần | Cách tích hợp |
|---|---|
| Mã nguồn Python của tool, Tkinter, BAT, WinGet và Deno | Không đưa vào APK. Tool gốc giữ nguyên. |
| `FFmpegExtractAudio` và FFprobe | Port nghiệp vụ sang MediaExtractor, MediaCodec và libmp3lame. FFprobe PC chỉ đo output Android khi kiểm thử. |
| Postprocessing cancel | Repository truyền cancellation tới vòng decode/encode, giải phóng MediaCodec và LAME trước khi dọn tệp staging. |
| Metadata và file nguồn | Android đọc title, artist, album. MP3 hợp lệ được sao chép nguyên byte. Khi chuyển mã, file người dùng là input chỉ đọc. |
| yt-dlp | Đã đánh giá dependency từ TASK 04E và mã hiện tại. Tệp HTTPS độc lập không cần extractor. Runtime yt-dlp Android ở TASK này **NOT_TESTED**. |

