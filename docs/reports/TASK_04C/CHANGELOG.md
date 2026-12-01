# Thay đổi TASK 04C

- Thêm descriptor và fixture resolver độc lập trong debug, cùng mục thử AAC/M4A và Opus/WebM trong Streaming PoC.
- Dùng MIME và thời lượng của descriptor khi tạo mục Media3. Bổ sung chẩn đoán MIME của audio track đang được chọn.
- Mở rộng server loopback hiện có để sinh hai fixture tổng hợp và phục vụ HTTP range đúng MIME.
- Thêm unit test cho fixture resolver và probe Gradle opt-in cho NewPipe Extractor v0.27.1 trên dữ liệu tổng hợp.
- Tạo tài liệu, log đã lọc và ảnh emulator của TASK 04C. Không thay Google Cloud, key, ký số, applicationId hoặc Room schema.
