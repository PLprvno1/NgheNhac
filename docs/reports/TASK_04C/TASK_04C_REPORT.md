# TASK 04C – Audio Resolver và Media3

Ngày 28/11/2026 · `F:\NgheNhac` · Chi phí **0 đồng**.

**Kết luận** GO cho kiểm chứng kỹ thuật với fixture được phép. **BLOCKED** cho luồng audio tách riêng từ YouTube. Chủ dự án xác nhận chưa có chấp thuận của YouTube cho phương thức NewPipe. Điều khoản dịch vụ giới hạn truy cập tự động. Developer Policies mục III.I.7–9 và III.I.14 giới hạn tách audio, phát nền và dùng công nghệ ngoài API Services để truy xuất nội dung. [Điều khoản dịch vụ](https://www.youtube.com/t/terms) · [Developer Policies](https://developers.google.com/youtube/terms/developer-policies#i-additional-prohibitions)

Một lượt tìm **Faded** trên Pixel_4 trả 10 kết quả thật. `search.list` và `videos.list` đều HTTP 200. Search, Home và các collection tiếp tục dùng IFrame cho video. [Kết quả kiểm thử](TEST_RESULTS.md)

NewPipe Extractor **v0.27.1** đã build trong một cấu hình Gradle debug được bật riêng. Hai test đối chiếu mô hình từ thư viện trên dữ liệu tổng hợp, gồm AAC/M4A, Opus/WebM và phân biệt manifest DASH inline với URL progressive. Bản debug thông thường dùng `FixtureAudioResolver` độc lập cho nguồn thử đã đăng ký. [Dependency](DEPENDENCY_REVIEW.md) · [Kiến trúc resolver](AUDIO_RESOLVER_ARCHITECTURE.md) · [Media3](MEDIA3_INTEGRATION.md)

| Mốc | Phép thử được phép | Riêng nội dung YouTube |
|---|---|---|
| DEPENDENCY_INTEGRATED | PASS, cấu hình debug opt-in build được | Áp dụng cho dependency, chưa chứng minh truy cập nguồn |
| AUDIO_STREAM_IDENTIFIED | PASS, mô hình NewPipe nhận diện AAC và Opus từ dữ liệu tổng hợp | BLOCKED |
| AUDIO_STREAM_RESOLVED | PASS, resolver trả descriptor cho hai fixture tự tạo | BLOCKED |
| AUDIO_PLAYBACK_VERIFIED | PASS, hai fixture AAC/M4A và Opus/WebM phát qua Media3 với audio track được chọn | NOT_TESTED, phụ thuộc resolver live |
| NATIVE_PLAYER_INTEGRATED | PASS, Full Player và Mini Player hiện có | NOT_TESTED |
| QUEUE_INTEGRATED | PASS, hai mục, Previous/Next và tự chuyển bài | NOT_TESTED |
| BACKGROUND_VERIFIED | PASS, Android Home, screen-off và media controls | NOT_TESTED |

TASK 04C hoàn tất phần kiểm chứng được phép. Tích hợp audio-only cho Home/Search/Collection phụ thuộc resolver và playback live hợp lệ. [Giới hạn](KNOWN_LIMITATIONS.md) · [Điều kiện để tiếp tục](USER_ACTION_REQUIRED.md)
