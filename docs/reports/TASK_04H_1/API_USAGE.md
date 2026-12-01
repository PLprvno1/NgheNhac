# Tavily API và chi phí

Trong lượt smoke, Android ghi một lần GET Usage thành công và bốn POST Search HTTP 200, mỗi POST báo một credit. Lượt gửi lại cùng từ khóa là cache hit. Lần thực hiện khi mất mạng không nhận phản hồi HTTP. Bản debug rỗng khóa từ chối trước khi kết nối.

Tổng xác nhận từ phản hồi là **4 credit**, theo Search basic trong gói miễn phí đã kiểm tra. Không ghi nhận chi phí trả phí. Số credit theo phản hồi và số Usage có thể cập nhật vào các thời điểm khác nhau. [Tavily Credits](https://docs.tavily.com/documentation/api-credits) · [Tavily Usage](https://docs.tavily.com/documentation/api-reference/endpoint/usage)
