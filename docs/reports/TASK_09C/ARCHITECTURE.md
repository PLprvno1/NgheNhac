# Kiến trúc TASK 09C

```text
YouTubePlayerActivity / IFrame video identity
  → OnlineDownloadAction (capture key + canonical URL + generation)
  → PythonMediaResolver (1 worker, queue 2, deadline 40s)
  → EmbeddedPythonBridge.youtubeResolve
  → youtube_resolver.resolve / yt-dlp YoutubeIE
  → YouTubeDirectDescriptor (audio HTTPS first-party)
  → DownloadSourceResolver.registerYouTubeDirect (RAM)
  → DownloadUi.confirm hiện có
  → DownloadRepository / service / AudioDownloadClient hiện có
  → MediaCodec → LAME 4.0 CBR192 → validation
  → MediaStore Music/NgheNhac → Room/local_tracks → Media3 hiện có
```

## Ràng buộc
- Mỗi lần nhấn capture đúng selection, không nhận kết quả cũ sau đổi bài. Sheet hiện có làm IFrame mất focus và unload; dùng identity đã kiểm trước sheet cộng generation/lifecycle guard, không yêu cầu IFrame đang unload trả URL lần nữa.
- Direct key dùng namespace YTDLP_YOUTUBE, ngăn file mapping cũ trở thành kết quả mới.
- Không dùng mapping registry để resolve audio. Không truy cập âm thanh ngoài YouTube/googlevideo trong luồng mới.
- Metadata transport chỉ HTTPS www.youtube.com, watch/public player API/public player JS metadata. Không thực thi JS, không cookie/account auth/proxy auth; DNS public, timeout, giới hạn response 8 MiB và redirect.
- Không tải video để chuyển sang audio. Chọn audio-only không DRM/fragment, không xử lý signatureCipher/n/PO token, không HLS/DASH/SABR.
- Locator media có thể chứa chữ ký server cấp; giữ nguyên locator đó, không giải/viết lại chữ ký. Java giới hạn HTTPS googlevideo, /videoplayback, expiry, media ID/itag và public endpoint qua từng redirect. Validator file URL thông thường vẫn giữ các hạn chế cũ.
- Headers qua bridge chỉ User-Agent; không cookie, authorization hoặc token tài khoản.
- Room task.url để trống cho locator network như thiết kế hiện có; signed URL không nằm trong attribution/log. Sau process death phải resolve lại để có địa chỉ mới; không hứa tự tiếp tục URL đã hết hạn.
- Deadline chỉ bỏ kết quả trễ; không thể cưỡng bức dừng CPython đang chạy. Worker/queue được giới hạn.
- Không tạo ExoPlayer mới. Native/offline/background dùng AudioPlaybackService/MediaSessionService hiện có.

Không thay Room schema, layout hay thuật toán encode/playback. Phần download manager thay đổi ở điểm handoff descriptor và phạm vi transport, không viết lại engine.
