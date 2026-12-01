# TASK 07B · Chuyển đổi MP3 và hoàn thiện nút tải

Android chuyển được WAV, M4A/AAC, FLAC và Ogg Vorbis thành MP3 thật qua MediaExtractor/MediaCodec và LAME 4.0. Kết quả được lưu trong Music/NgheNhac và vào bộ lọc Tải từ NgheNhac. Với tệp hợp lệ đã là MP3, downloader giữ nguyên byte. Room giữ schema 3.

Danh mục có bốn bản ghi CC0. Hai mục OpenGoldberg được nối bằng video ID YouTube hoặc permalink SoundCloud chính xác. YouTube thực tế lưu Ogg từ Wikimedia và encode MP3 trên Pixel_4. SoundCloud lưu MP3 từ Free Music Archive đồng nhất byte với nguồn. Việc lưu trực tiếp stream nhúng của cả hai nền tảng vẫn BLOCKED.

Android native chạy thật trên Pixel_4 API 37 x86_64. Build đóng gói cả x86_64 lẫn arm64-v8a và xác minh 16 KB alignment. Runtime ARM và thiết bị trang 16 KB chưa kiểm thử. Một ExoPlayer của app tiếp tục đảm nhiệm toàn bộ nghe nhạc. Chi phí 0 đồng.

Xem [kiểm thử](TEST_RESULTS.md), [nguồn phát hành](DOWNLOAD_SOURCE_REVIEW.md) và [giới hạn](KNOWN_LIMITATIONS.md).

