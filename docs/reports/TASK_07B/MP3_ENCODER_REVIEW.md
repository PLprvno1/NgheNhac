# So sánh MP3 encoder

| Phương án | Kết quả |
|---|---|
| FFmpeg Android | Có libmp3lame khi cấu hình build phù hợp. FFmpegKit cũ đã nghỉ, FFmpegKitNext hiện cung cấp source. Build cả x86_64 và arm64-v8a cần cân đối binary, flag license và kiểm tra 16 KB. [FFmpegKit](https://github.com/arthenica/ffmpeg-kit), [FFmpeg license](https://ffmpeg.org/legal.html) |
| MediaExtractor/MediaCodec + libmp3lame | **Đã chọn.** Bộ giải mã Android đưa PCM theo block vào LAME 4.0. Wrapper JNI nhỏ và libmp3lame là thư viện động riêng. CBR 192 kbps, kiểm tra output bằng Android. [LAME 4.0](https://lame.sourceforge.io/download.php), [Android media formats](https://developer.android.com/media/platform/supported-formats) |
| Python/Chaquopy | Có thể đóng gói Python cho hai ABI. Plugin không tự cung cấp FFmpeg Android, và Python tăng payload mà không giải quyết thêm codec. [Chaquopy](https://chaquo.com/chaquopy/doc/current/android.html) |

LAME là GNU Library GPL phiên bản 2 hoặc mới hơn theo mã nguồn phát hành. Source upstream và SHA-256 được giữ trong project, kèm công cụ build, wrapper, cấu hình và bản license trong asset APK. ExoPlayer không tham gia decode cho conversion.

