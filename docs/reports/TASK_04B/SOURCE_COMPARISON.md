# So sánh nguồn theo mục tiêu TASK 04B

Điều kiện trước khi tích hợp là quyền truy cập API và quyền phát đúng nội dung, lãnh thổ, ứng dụng và chế độ. Cột điểm diễn tả khả năng cho NgheNhac trong cấu hình hiện có. Nguồn vướng điều kiện bắt buộc bị loại khỏi tích hợp dù catalog lớn.

Điểm quy đổi từ mức 0 đến 5. Mức 0 là thiếu khả năng hoặc chứng cứ để cấp điểm. Mức 1 là hẹp, mức 2 có giới hạn đáng kể, mức 3 khả thi với điều kiện, mức 4 phù hợp phần lớn, mức 5 đáp ứng rõ. Điểm mỗi cột = mức × trọng số ÷ 5. Với kho nhạc, mức 5 cần danh mục mainstream rộng, mức 4 có catalog thương mại rộng theo thị trường, mức 3 có lượng lựa chọn đáng kể, mức 2 thiên về cộng đồng hoặc một số thể loại, mức 1 là tập chọn hẹp, mức 0 là chưa có kho đi kèm. Đây là chấm điểm kiến trúc và điều kiện sử dụng, không phải kết quả đo tải hoặc đếm bài.

Tổng 100 là mức phù hợp đồ án trước khi áp dụng điều kiện bắt buộc. Cột kỹ thuật cộng audio, ổn định, Media3, nền, tích hợp và bảo trì. Phần 45 điểm còn lại đến từ độ phủ kho nhạc và chi phí.

| Phương án | Audio 20 | VN 20 | Quốc tế 15 | 0đ 10 | Ổn định 10 | Media3 10 | Nền 5 | Tích hợp 5 | Bảo trì 5 | Kỹ thuật /55 | Đồ án /100 | Điều kiện/phù hợp đồ án |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| YouTube IFrame | 0 | 20 | 15 | 10 | 8 | 0 | 0 | 5 | 4 | 17 | 62 | GO cho discovery/video foreground. NO-GO cho audio-only. |
| YouTube Music hoặc trích xuất đưa vào Media3 | 20 | 20 | 15 | 8 | 2 | 10 | 5 | 1 | 1 | 39 | 82 | Điểm giả định khả năng kỹ thuật của trích xuất. Loại theo điều khoản và độ bền. |
| Audius | 20 | 4 | 6 | 10 | 6 | 10 | 4 | 4 | 3 | 47 | 67 | Có triển vọng cho mục indie độc lập, không chọn làm nguồn chính. |
| Jamendo | 20 | 0 | 6 | 8 | 6 | 10 | 4 | 3 | 3 | 46 | 60 | Có điều kiện với tài khoản dev, phi thương mại và license bài. |
| SoundCloud | 16 | 8 | 9 | 2 | 6 | 6 | 2 | 2 | 3 | 35 | 54 | Full/preview theo bản thu. Artist Pro và ràng buộc REST, hoặc Widget giới hạn. |
| Spotify App Remote | 20 | 16 | 15 | 0 | 8 | 0 | 5 | 2 | 3 | 38 | 69 | NO-GO với ngân sách và yêu cầu Media3. Nền thuộc app Spotify. |
| Apple MusicKit | 20 | 16 | 15 | 0 | 8 | 0 | 5 | 2 | 3 | 38 | 69 | NO-GO với ngân sách và yêu cầu Media3. Full track trong SDK có thuê bao. |
| Zing MP3 | 0 | 20 | 9 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 29 | Độ phủ thuộc app chính thức. Chưa có quyền, SDK và công bố chi phí cho NgheNhac. |
| NhacCuaTui | 0 | 20 | 9 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 29 | Cần xác nhận trực tiếp với nhà cung cấp trước khi đánh giá lại. |
| Internet Archive | 16 | 4 | 6 | 10 | 4 | 8 | 4 | 3 | 2 | 37 | 57 | Tuyển từng bản theo quyền. Kho dự trữ, không đại diện mainstream. |
| Commons / nguồn mở đã duyệt | 20 | 0 | 3 | 10 | 6 | 10 | 5 | 4 | 3 | 48 | 61 | Chọn cho PoC. Kết luận kỹ thuật dựa vào đúng hai bản công cộng và ghi nhận HTTP 429. |
| Navidrome / OpenSubsonic | 20 | 0 | 0 | 8 | 6 | 10 | 5 | 3 | 4 | 48 | 56 | CONDITIONAL GO cho thư viện cá nhân và server có sẵn. |
| HTTPS cá nhân, tệp được phép | 20 | 0 | 0 | 8 | 6 | 10 | 5 | 4 | 3 | 48 | 56 | Dự phòng tối thiểu, chi phí vận hành tùy hạ tầng. |

Spotify và Apple Music đạt điểm kho dựa trên danh mục tiêu dùng, chưa được kiểm chứng full track trong NgheNhac. Zing và NCT chỉ lấy điểm kho của dịch vụ chính thức vì không có căn cứ cho các cột tích hợp. Hai phương án self-host có 0 điểm kho đi kèm và tăng giá trị khi người dùng có tệp đủ quyền. Điểm ổn định Commons phản ánh cả chuẩn HTTPS công khai và giới hạn CDN quan sát được trong buổi chạy, không hàm ý SLA. Với Audius, điểm VN/quốc tế đã hạ theo kết quả tìm kiếm mẫu, xem [ma trận catalog và quyền](AUDIO_SOURCE_RESEARCH.md) và [bằng chứng](TEST_RESULTS.md).

**Kết luận.** Giữ YouTube cho discovery/video, cân nhắc Commons hoặc danh mục mở có duyệt quyền để demo native, và giữ Navidrome làm hướng dự phòng. Báo cáo chưa xác định nguồn thay thế mainstream đồng thời đáp ứng 0 đồng, không thuê bao và nhạc Việt lẫn quốc tế. Tích hợp chính thức cần quyết định của chủ dự án.
