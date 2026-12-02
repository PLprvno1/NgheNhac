# API capability audit

Đối chiếu tài liệu chính thức truy cập ngày 01/12/2026. Cấu hình cục bộ được giữ nguyên; không gọi API live để tránh tiêu quota và không đọc/in khóa bí mật.

| Nguồn | Đang dùng theo source | Chưa khai thác / cơ hội | Giới hạn và đánh giá |
|---|---|---|---|
| YouTube Data API v3 | Search, collection/channel/playlist metadata, thumbnails, availability filters | Cache có thời hạn, phân trang có chủ đích, hiển thị attribution/nguồn rõ; tận dụng videos.list metadata hợp lý | Default quota tài liệu: 10,000 units/day cho hầu hết methods; search.list riêng 100 calls/day (mỗi call 1 unit), pages thêm tốn quota. API key trong mobile client có thể bị trích xuất: cần restrict key trong Cloud Console, không lưu trong Room/log. |
| YouTube IFrame | Embed playback, player state/time/title, seek/control trong foreground | Nối state, lỗi và accessibility rõ hơn; hỗ trợ mở ngoài khi embed không khả dụng | Đây là video embed, không phải audio-only SDK. Phải giữ player branding/ads/controls và quy tắc IFrame. Data API terms cấm dùng phương thức khác để truy cập YouTube audiovisual content trong ngữ cảnh API client; task audit không xác nhận downloader hợp lệ. |
| SoundCloud Widget | Widget playback/playlist, oEmbed lấy embed/title/thumbnail; discovery dùng public links | Dùng Widget API state làm nguồn sự thật, giảm truy vấn oEmbed lặp, cache an toàn metadata | Tài liệu SoundCloud nêu Widget hoặc stream URL; stream/API access cần điều kiện client/authorization. Quota phụ thuộc client_id và headers; docs rate limit hiện nêu general khoảng 100 req/min, search 3,000/hour, stream 1,500/day, download 10/min — thay đổi theo app, kiểm tra response headers. Chưa kiểm thử API stream chính thức của app. |
| Tavily Search API | Có key/config và code search bridge; dùng tìm public SoundCloud pages | Thêm debounce/cache, giới hạn kết quả và dedup URL, kiểm tra outbound link trước mở | Chưa xác minh quota còn lại/đơn giá của tài khoản, không gọi API vì tiêu quota. Search web trả về discovery, không cấp quyền phát/tải; key nhúng APK có thể bị trích xuất. Xác thực hiện hành/plan tại dashboard trước khi mở rộng. |
| Media3 1.11.1 | Một ExoPlayer + MediaSessionService, queue/notification, foreground/local playback | MediaLibraryService, Android Auto/cast chỉ nếu product cần; state/recovery UX | Android chính thức khuyến nghị giữ player/session trong MediaSessionService cho background. Không cần player thứ hai. Compatibility phụ thuộc API/device/codecs; cần thiết bị thật cho headset/Bluetooth. |
| Room | Thư viện, playlist, favorites, history/statistics và snapshot liên quan | Transactional reconcile MediaStore/file deletion, index/query profiling | Dữ liệu local bền; DB không tự phản ánh file bị xóa ngoài app. TASK10 integrity/PK preservation đạt; migration và lifecycle vẫn cần regression. |
| MediaStore | Import/local downloaded music, URI playback | Permission UX theo API Android, rescan/reconcile, metadata consistency | URI và quyền truy cập có thể đổi/mất khi file xóa/di chuyển; UI phải phân biệt file thiếu. |
| Chaquopy 17.2 + yt-dlp | Python runtime và resolver tích hợp ở debug/demo theo cấu hình | Chỉ dùng trong scope nguồn được cho phép; đo APK/memory startup | Demo APK tăng đáng kể do Python/ABI; TASK10 đo ~52.21 MiB so Standard ~12.03 MiB. Chaquopy docs: mỗi ABI thêm vài MiB; Python không cần thiết cho Standard. yt-dlp build được không chứng minh quyền/khả năng truy cập mọi website. |
| MediaCodec + LAME | Decode/encode MP3 trong download/conversion pipeline | Giữ original nếu phù hợp, validate MIME/duration/metadata, dọn staging | CPU, dung lượng tạm, codec/format khác nhau; 192 kbps là encode setting chứ không tăng chất lượng nguồn thấp. TASK09E converter regression không chứng minh tải live mọi nguồn. |

## Tài liệu chính thức
- [YouTube quota](https://developers.google.com/youtube/data/determine_quota_cost)
- [YouTube Developer Policies](https://developers.google.com/youtube/terms/developer-policies)
- [YouTube IFrame API](https://developers.google.com/youtube/iframe_api_reference)
- [SoundCloud API guide](https://developers.soundcloud.com/docs/api/guide), [rate limits](https://developers.soundcloud.com/docs/api/rate-limits), [oEmbed](https://developers.soundcloud.com/docs/oembed)
- [Tavily Search API](https://docs.tavily.com/documentation/api-reference/endpoint/search), [plans](https://www.tavily.com/#pricing) (plan/quota cần xác nhận trong account dashboard)
- [Media3 background playback](https://developer.android.com/media/media3/session/background-playback)
- [Chaquopy Android](https://chaquo.com/chaquopy/doc/current/android.html), [FAQ size](https://chaquo.com/chaquopy/doc/current/faq.html)

Ngày truy cập cho toàn bộ nguồn: 01/12/2026.
