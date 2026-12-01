# Giới hạn

- CCC dùng API public phục vụ media riêng. Kết quả không xác nhận rằng NewPipe hoặc yt-dlp hiện lấy được audio YouTube trong môi trường NgheNhac.
- HTTP 206 xác nhận một đáp ứng byte range. Khả năng decode, READY, Seek và thời gian tới âm thanh đầu tiên trên emulator chưa đo trong lượt này.
- Chưa thử Chaquopy và JS runtime trong APK, chưa dựng bridge B2 và chưa thử URL hết hạn, header đặc thù, adaptive manifest hoặc cookie/token. Phép thử chọn asset HTTPS công khai không ký.
- Không thay đổi applicationId, Cloud, key, schema Room, Snapshot hoặc routing IFrame.
