# Kết quả kiểm thử TASK 04E

Nguồn thử thật là **Lightningtalks**, Sarah / Entropia / CCC, Gulaschprogrammiernacht 21, giấy phép **CC BY 4.0**. media.ccc.de công bố bản MP3 và Opus, đồng thời cung cấp API công khai cho ứng dụng player. Phép thử không tạo tệp audio. [Trang nội dung và credit](https://media.ccc.de/v/gpn21-6-lightningtalks) · [Public API](https://github.com/voc/voctoweb#public-json-api)

| Mức | CCC | YouTube |
|---|---|---|
| LEVEL 1 · Dependency | PASS. NewPipe v0.27.1 trên JVM 17 và yt-dlp 2026.11.23 trên Python 3.14.10 chạy được trên PC. | PASS cho NewPipe opt-in ở TASK 04C. B1 Android chưa được build. |
| LEVEL 2 · Metadata thật | PASS. Cả hai trả title và thời lượng 2.635 giây. | PASS từ Data API TASK 04C. Chưa gọi NewPipe hoặc yt-dlp live trên YouTube. |
| LEVEL 3 · Descriptor thật | PASS. NewPipe nhận 2 audio và 4 video, adapter chọn HTTPS progressive MP3. yt-dlp chọn MP3 với `vcodec=none`. CDN trả 206, MIME `audio/mpeg`, 1.024 byte. | BLOCKED. Chưa xác minh phương thức truy cập audio riêng được phép. |
| LEVEL 4 · Phát từ descriptor | NOT_TESTED. Dừng phép thử CCC ở resolver và HTTP Range. | NOT_TESTED. Chưa có descriptor live. |
| LEVEL 5–7 · Full Player, Mini/Queue, Background/Notification | NOT_TESTED trong TASK 04E. | NOT_TESTED cho audio YouTube. |

Thời gian trên PC trong lần ghi log là 3.424 ms cho NewPipe, 1.480 ms cho yt-dlp và 1.316 ms cho Range. Đây là một mẫu cho mỗi đường, không dùng để so sánh hiệu năng. NewPipe không nhận byte audio. Phép thử Range riêng giữ 1.024 byte trong bộ nhớ, không phát hoặc ghi xuống đĩa. [Log NewPipe](logs/newpipe-ccc.log) · [Log yt-dlp](logs/ytdlp-ccc.log)

Không có ảnh emulator mới. Không chạy lại playback fixture, smoke Data API hoặc build APK release.
