# TASK 00B — Tích hợp YouTube và kiểm chứng nguồn nhạc

**27/11/2026 · COMPLETED · GO cho video foreground**

PoC Android đã tìm YouTube bằng key giới hạn cho APK debug, hiển thị metadata thật và mở IFrame trực tiếp từ kết quả. Chọn **YouTube Data API v3 + YouTube IFrame Player** làm nguồn online cho video nhạc. SAF/MediaStore và Media3 là hướng cho thư viện audio cục bộ và phát nền ở TASK 01.

## Tích hợp và kết quả

- Tạo `youtube.local.properties` với key LAB theo cơ chế Gradle sẵn có. File được Git ignore và chỉ bản build debug nhận giá trị. APK chứa key debug có thể trích xuất, nên dùng trong môi trường LAB.
- SHA-1 đọc từ chứng thư ký APK khớp cấu hình đã cung cấp. Runtime gửi `X-Android-Package` từ package đang chạy và `X-Android-Cert` từ chứng thư. Google chấp nhận request search và metadata với giới hạn Android và API hiện tại. [Hướng dẫn Google](https://docs.cloud.google.com/docs/authentication/api-keys#android_apps)
- Mẫu chính gồm 10 từ khóa và trả 99 hàng hiển thị, có nhạc Việt Nam, nhạc quốc tế, lo-fi và remix. Mẫu có video từ kênh nghệ sĩ cùng bản lời, live, karaoke và bản mix. Trong truy vấn “Blinding Lights”, bản lời từ kênh khác đứng trước bản lyric chính thức của nghệ sĩ. PoC ghi rõ tên kênh và ưu tiên chọn đúng kênh khi kiểm thử.
- Phát trực tiếp từ kết quả tìm thật trên Pixel_4 đạt **5/5**. Các bước kiểm chứng gồm mở Activity, thấy player, Play, Pause, Resume, Seek và Back. Kết quả còn hiển thị khi trở lại, IFrame được dỡ khi mất foreground. [Kết quả kiểm thử và bằng chứng](TEST_RESULTS.md)
- Tìm kiếm báo rõ khi thiết bị mất mạng, **Thử lại** nhận kết quả sau khi mạng trở lại. Tải trang EDM thứ hai đưa danh sách lên 19 kết quả duy nhất. WAV cục bộ vẫn phát, tạm dừng và phát hết khi không có mạng.
- Build và install debug thành công. Kiểm thử unit phân biệt lỗi key, Android restriction, API restriction, API bị tắt, permission và quota. Lỗi runtime cung cấp hướng xử lý, không tự thử lại. Với video bị chặn nhúng, có nút mở trang YouTube. [Thay đổi kỹ thuật](CHANGELOG.md)

## Phạm vi và chi phí

**0 đồng phát sinh.** TASK 00B gửi **19 lượt `search.list`** và **17 lượt `videos.list`**. Quota mặc định theo project là 100 lượt tìm/ngày và 10.000 đơn vị/ngày cho nhóm phương thức dùng chung, gồm `videos.list` với một đơn vị mỗi batch. Các số đo chỉ tính request của TASK 00B. [Quota và audit](https://developers.google.com/youtube/data/guides/quota_and_compliance_audits) · [Chi phí videos.list](https://developers.google.com/youtube/data/reference/rest/v3/videos/list)

Mẫu đủ để chọn nguồn cho demo, phạm vi nhỏ và cần kiểm tra thêm trên thiết bị thật tại Việt Nam. Trình phát quyết định quyền phát cuối cùng theo từng video, thiết bị và vùng. Luồng YouTube dành cho video hiển thị, giới hạn nền, audio-only và tải xuống theo điều khoản. [Chính sách YouTube](https://developers.google.com/youtube/terms/developer-policies)

## Đề xuất TASK 01

1. Giữ hai luồng video online foreground và audio cục bộ. Dùng Media3 và MediaSessionService cho nền, queue và điều khiển màn hình khóa của nguồn phù hợp.
2. Tách repository, nguồn video và controller. Bổ sung giao diện Java/XML/Material, điều hướng, menu, Intent và animation đúng yêu cầu bài chấm. Thử thêm trên máy thật và dùng dữ liệu từ bài thử để điều chỉnh thứ hạng hoặc bộ lọc thể loại.

[Việc cần người dùng thực hiện](USER_ACTION_REQUIRED.md)
