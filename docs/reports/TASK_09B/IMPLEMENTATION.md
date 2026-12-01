# Triển khai
## Identity và xác nhận
YouTubeDownloadRequest là record bất biến gồm videoId, canonicalPage và selection generation. Chỉ nhận ID11 ký tự hợp lệ, canonical watch URL khớp chính ID đó. Không nhận playlist, URL media tùy ý hoặc ID cũ.

OnlineDownloadAction:
1. Ưu tiên file local đã có/job đang chạy theo exact sourceKey, không cần Internet/IFrame để mở.
2. Với yêu cầu tải mới, dùng official IFrame getVideoUrl để đối chiếu current video trước khi mở sheet.
3. Callback chỉ có hiệu lực khi key/generation vẫn hiện hành; key đổi thì đóng confirmation cũ.
4. Khi xác nhận, kiểm lại generation, lifecycle và host trước handoff.

Player chủ động unload IFrame khi sheet lấy focus theo cơ chế foreground hiện có. Vì vậy identity được xác minh **trước sheet** và giữ bất biến trong sheet; không cố truy cập IFrame đã unload khi nhấn xác nhận. Stale start-view cũng không tạo job sau A→B→A.

YouTubePlayerActivity chỉ thêm hook đọc identity bằng API chính thức. Không sửa HTML/JS player, cách phát, quy tắc unload, không tạo WebView/ExoPlayer khác.

## Source và file
DownloadSourceResolver thêm resolveYouTube và giữ licenseSource từ catalog. Không thêm Python YouTube adapter. DownloadUi có overload BooleanSupplier canStart; các luồng khác giữ default hiện có.

DownloadRepository tái sử dụng transfer/verifyRecording/encode/MediaStore, bổ sung attribution cho mapping YouTube. Output mới là MP3 CBR192 kbps do LAME4.0/JNI cũ. Sidecar canonical/rights/checksum, không media URL hoặc credential.

Không sửa schema3, AudioConverter, DownloadFileStore, TransferService, AudioPlaybackService, NativePlayback, Home/Search, SoundCloud hoặc Python module. Không thêm dependency hay UI mới.
