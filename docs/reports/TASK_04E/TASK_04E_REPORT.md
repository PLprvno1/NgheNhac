# TASK 04E – Kiểm chứng NewPipe và yt-dlp

**YouTube audio-only vẫn BLOCKED.** Trong phép thử mới trên PC, cả NewPipe v0.27.1 lẫn yt-dlp 2026.11.23 đều lấy được descriptor MP3 thật từ bản ghi [Lightningtalks](https://media.ccc.de/v/gpn21-6-lightningtalks) của media.ccc.de, phát hành theo CC BY 4.0. CDN trả HTTP 206 cho đúng 1.024 byte. Kết quả đạt **LEVEL 3 cho media.ccc.de**. Phép thử dừng trước bước phát qua Media3 và không dùng resolver với YouTube.

1. **NewPipe còn thiếu gì?** Lớp lấy `StreamInfo` bằng transport được phép trên Android, ánh xạ lỗi theo nguồn và đường bàn giao descriptor vào session hiện tại. Smoke test dùng JAR đã pin và transport giới hạn vào API công khai CCC. Adapter TASK 04D đã nhận được `StreamInfo` thật và chọn audio. [Kiến trúc](AUDIO_RESOLVER_ARCHITECTURE.md)
2. **Tái sử dụng gì từ tool Windows?** Cách xử lý một mục, tách metadata và chọn audio với yt-dlp. API Python chạy được ở chế độ đọc metadata và chọn format mà không gọi phần ghi file hay hậu kỳ. [Rà nguồn tool](TOOL_SOURCE_REVIEW.md)
3. **Chạy Python trực tiếp trên Android được không?** Tài liệu Chaquopy 17.2 khớp dải AGP, minSdk và ABI của project. Tích hợp yt-dlp và các phụ thuộc runtime YouTube trên APK hiện tại chưa được kiểm thử. [Ma trận kỹ thuật](TECHNICAL_COMPARISON.md)
4. **Cần backend không?** NewPipe native không cần backend nếu app được phép lấy descriptor trực tiếp. Với yt-dlp, một bridge metadata riêng trên PC là cách thử tích hợp gọn hơn việc nhúng Python. Phép thử đã dùng một tiến trình trên PC, chưa dựng server.
5. **Đã kiểm chứng nguồn thực tế?** Có, media.ccc.de qua hai resolver và một yêu cầu Range. [Kết quả và số đo](TEST_RESULTS.md)
6. **Đã phát audio YouTube qua Media3?** Chưa. Mức LEVEL 4–7 không được xác nhận trong TASK 04E.
7. **Điểm chặn cụ thể?** Chưa xác minh được phương thức được phép lấy luồng audio riêng từ YouTube cho app. Không có phản hồi HTTP live từ hai extractor trên YouTube để quy kết lỗi cho thư viện, Android hoặc codec. [Chính sách YouTube](https://developers.google.com/youtube/terms/developer-policies#i-additional-prohibitions)
8. **Hướng đáng tiếp tục nhất?** Ưu tiên NewPipe Java với transport hợp lệ và một descriptor progressive được cấp quyền. Giữ yt-dlp trên PC làm công cụ đối chiếu khi cần. Giữ Data API/IFrame cho đường YouTube hiện tại.

Thực hiện ngày 28/11/2026 tại `F:\NgheNhac`. Chi phí **0 đồng**. APK và UI hiện tại giữ nguyên.
