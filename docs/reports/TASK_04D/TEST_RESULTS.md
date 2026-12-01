# Kết quả kiểm thử TASK 04D

Ngày 28/11/2026, giờ Việt Nam. Phép thử mới chạy trên PC trong JVM 17 với JAR NewPipe Extractor v0.27.1 lấy từ cache Gradle của TASK 04C. Chương trình thử nằm trong thư mục tạm, dùng ID theo cú pháp YouTube và một `Downloader` chỉ ném lỗi tại chỗ. Không dùng payload media, phản hồi ghi sẵn hay kết quả tìm kiếm thực.

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| ID → LinkHandler → StreamExtractor | PASS | ID được giữ nguyên ở hai đối tượng. Tạo extractor không gọi transport. |
| StreamExtractor → StreamInfo | PASS cho phép thử ranh giới | `StreamInfo.getInfo` chạm `Downloader` đúng một lần. Transport báo lỗi offline theo thiết kế. 0 HTTP request, 0 descriptor. |
| NewPipe adapter và bộ chọn | PASS offline, 6 test | AAC ưu tiên trước Opus và MP3. Opus đủ điều kiện khi AAC ngoài phạm vi đã duyệt. Không nhận video-only, DASH/HLS, HTTP không mã hóa, mục sai ID, quá hạn, trả phí hoặc URI ngoài phạm vi. URI không xuất hiện trong chẩn đoán. |
| Compile Java debug thông thường | PASS | `compileDebugJavaWithJavac` hoàn tất với constructor descriptor tương thích. |
| NewPipe lấy descriptor trực tiếp từ YouTube | BLOCKED | Thiếu đường truy cập đã được YouTube cho phép. Phép thử offline không đo khả năng lấy stream thật. |
| CDN, codec thực, seek và lỗi live của YouTube | NOT_TESTED | Chưa có stream được cấp quyền để gọi và đo. |
| YouTube Data API, IFrame và playback qua Media3 | NOT_TESTED lại | Kế thừa TASK 04B/04C. HTTP 200 khi tìm kiếm và bằng chứng playback Media3 ở task trước có phạm vi riêng. |
| PoC live, Home/Search/Queue/Background trên emulator | NOT_TESTED | Phụ thuộc descriptor live. |

[Log ranh giới](logs/resolver-boundary.log) · [Log bộ chọn](logs/selector-check.log). Không có ảnh emulator mới vì không mở PoC live.
