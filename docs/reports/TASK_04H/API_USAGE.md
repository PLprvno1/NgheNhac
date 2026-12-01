# Tavily API và chi phí

Kiểm tra ngày 28/11/2026. `GET /usage` xác nhận gói **Researcher**, hạn mức **1.000 credit/tháng** và pay-as-you-go chưa có hạn mức. Bridge chỉ gọi Search khi kiểm tra thấy gói miễn phí, không có mức trả phí và còn credit. [Usage API](https://docs.tavily.com/documentation/api-reference/endpoint/usage) · [Credits Tavily](https://docs.tavily.com/documentation/api-credits)

| Nhóm | POST /search | Credit báo trong phản hồi |
| --- | ---: | ---: |
| Smoke đầu tiên trên PC | 1 | 1 |
| Bộ 10 truy vấn chất lượng | 10 | 10 |
| Emulator qua bridge | 3 | 3 |
| Kiểm tra metadata và playback sau chỉnh sửa | 1 | 1 |
| **Tổng** | **15** | **15** |

Có thêm các lần gọi `GET /usage` để kiểm tra gói và hạn mức. Tra cứu lại kết quả có trong cache bridge, thao tác Back, đổi tab, xoay hoặc đổi theme không tạo POST Tavily. Mô phỏng mất bridge dừng tại Android.

Kết quả đo cuối từ `GET /usage` vẫn báo plan usage 0 và paygo usage 0 dù 15 phản hồi Search báo 15 credit. Báo cáo ghi số credit theo từng phản hồi Search và không suy diễn số dư đã cập nhật. **Chi phí trả phí ghi nhận tại thời điểm kiểm tra là 0 đồng.**
