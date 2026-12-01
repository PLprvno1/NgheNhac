# MP3 gốc và chuyển đổi

**PASS cho tải MP3 gốc. PARTIAL cho chuyển mã.** Máy chủ Wikimedia đã encode tệp MP3. Tệp lưu trên Pixel_4 được nhận nguyên byte, không encode lại. Tệp tham chiếu dài 254,179 giây, 44100 Hz, stereo, 4.028.703 byte theo FFprobe. Android xác minh codec và thời lượng trước khi công bố.

Android công bố decoder MP3 trong bảng media chuẩn. Không có encoder MP3 bắt buộc từ MediaCodec. FFmpegKit cũ đã nghỉ, bản kế nhiệm hiện phân phối mã nguồn. Tích hợp chuyển mã cần bản build Android có thể kiểm chứng cho x86_64 và arm64-v8a cùng kiểm tra ghi nhận license. Trình tải hiện từ chối đầu vào sai codec và scanner giữ nguyên các định dạng thiết bị Media3 hỗ trợ. [Android media formats](https://developer.android.com/media/platform/supported-formats), [FFmpegKit](https://github.com/arthenica/ffmpeg-kit), [Giấy phép FFmpeg](https://ffmpeg.org/legal.html)

