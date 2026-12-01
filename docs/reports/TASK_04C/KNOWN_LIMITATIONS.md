# Giới hạn

- **BLOCKED.** Chưa có chấp thuận cho truy cập audio riêng từ YouTube bằng NewPipe. Vì vậy chưa có format, bitrate, độ dài, thời hạn địa chỉ hoặc kết quả HTTP playback thật của NewPipe trên YouTube. [Điều khoản](https://www.youtube.com/t/terms) · [Developer Policies](https://developers.google.com/youtube/terms/developer-policies#i-additional-prohibitions)
- Descriptor kiểm thử dùng audio tự tạo qua loopback. Không suy rộng về kho YouTube, CDN thật, chất lượng thích ứng, DASH/HLS, địa lý, DRM hoặc tài khoản.
- Xử lý lỗi đã triển khai trong ngữ cảnh hạn chế của fixture và Media3. Kịch bản URL hết hạn, 403/429 của stream thực, bản bị xóa, đăng nhập bắt buộc và retry theo chính sách nguồn ở trạng thái NOT_TESTED. HTTP 200 của Data API chỉ xác nhận tìm kiếm và metadata.
- Không có UI nghe YouTube audio-only trong Home, Search hoặc Collection. Queue fixture chỉ lưu trong phiên và không trộn mục local với fixture. Playback online không được khôi phục từ snapshot.
- Probe dependency kiểm tra đóng gói và Java model. Phát trên emulator dùng APK debug thông thường và fixture resolver của ứng dụng.
