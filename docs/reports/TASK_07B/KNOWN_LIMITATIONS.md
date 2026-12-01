# Giới hạn

- **BLOCKED** · Lưu nội dung trực tiếp từ stream của YouTube IFrame hoặc SoundCloud Widget. Các mapping CC0 đã xác minh dùng file từ Wikimedia hoặc Free Music Archive.
- **NOT_SUPPORTED** · DRM, URL ký/hết hạn, tải hàng loạt, PCM hơn hai kênh và tùy chọn bitrate khác 192 kbps cho conversion.
- **NOT_TESTED** · Runtime trên điện thoại arm64-v8a, thiết bị cấu hình trang 16 KB, Android 7–9, MP4 có video và yt-dlp Android. ABI và ELF đã được kiểm tra riêng.
- MP3 encode có encoder delay/padding. Với tệp PCM có sample rate ngoài nhóm 32/44,1/48 kHz, output chọn 44,1 kHz để giữ CBR 192 kbps. Bản MP3 đầu vào đã hợp lệ giữ byte gốc.
- Output encode giữ tag văn bản khi đọc được. Artwork nhúng của input không được chuyển sang ID3 của file encode. Bản MP3 pass-through giữ nguyên metadata trong file.
- TransferService dùng giới hạn foreground dataSync của Android và chỉ được khởi động sau thao tác xác nhận. Mỗi lúc chỉ có một encoder, tối đa hai worker transfer.

