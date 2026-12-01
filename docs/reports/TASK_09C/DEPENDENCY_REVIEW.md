# Dependency/runtime review

Đã đọc lại báo cáo TASK09A/09B và hàm download_audio/progress hook trong Tai_am_thanh_Windows/app.py. Tool Windows dùng YoutubeDL, chọn bestaudio/best, single item và FFmpeg MP3 192 kbps; phần phụ thuộc Windows không phù hợp để copy nguyên khối sang Android.

| Thành phần | Kết quả Android |
|---|---|
| Chaquopy | 17.2.0, giữ cấu hình TASK09A |
| Python runtime | 3.13.16, log trực tiếp Android |
| yt-dlp | 2026.11.23, YoutubeIE chạy thật |
| Python TLS/urllib/DNS/JSON | Hoạt động cho watch/player API trên emulator |
| yt-dlp-ejs | Không có/không cài |
| Deno, Node, QuickJS, Bun | Không có/không cài |
| FFmpeg executable | Không cần cho luồng này; MediaCodec/LAME hiện có chuyển audio |
| Media3/LAME/MediaCodec | Giữ version và pipeline có sẵn, MP3 mới kiểm được 192 kbps |

[Tài liệu EJS upstream](https://github.com/yt-dlp/yt-dlp/wiki/EJS) mô tả JavaScript runtime và yt-dlp-ejs cho xử lý challenge. Bản này không triển khai khả năng ấy. Resolver tắt remote components, token fetching và không cài solver. Cảnh báo thiếu JS vẫn xuất hiện, nhưng không thể từ đó kết luận mọi video đều bị chặn: lần thực tế này server trả ba URL audio trực tiếp mà không có n/signatureCipher.

Source yt-dlp đã cài cho thấy default JS-less client là visionos. Cấu hình cuối không ép player_client và không thử nhiều client sau HTTP403; log player request cho thấy VISIONOS. Không thay đổi giới hạn truy cập khi server yêu cầu đăng nhập, token, DRM hoặc challenge.

Build có hai ABI theo module cũ (x86_64, arm64-v8a). Chỉ x86_64 Pixel_4 API37 được thực thi; arm64 runtime, Android24 và thiết bị vật lý chưa kiểm chứng. Không nâng dependency hoặc cài thêm runtime trong TASK09C.
