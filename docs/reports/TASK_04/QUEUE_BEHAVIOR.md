# Hành vi hàng đợi

## Audio cục bộ

| Thao tác | Hành vi |
|---|---|
| Phát ngay | Thay Timeline bằng danh sách đang duyệt và chọn mục được nhấn. Dùng được với Thư viện, Yêu thích, Nghe gần đây và kết quả cục bộ. |
| Phát tiếp theo | Chèn ngay sau bài hiện tại trong lượt phát. Với Shuffle, app sửa hoán vị của Media3. Bài đang phát tiếp tục từ vị trí hiện tại. |
| Thêm vào hàng đợi | Thêm cuối thứ tự đang có hiệu lực. Với hàng đợi trống, cả thao tác thêm và phát tiếp theo tạo mục đầu ở trạng thái Pause. |
| Xóa một mục | Xóa theo ID của lần xuất hiện. Queue Editor bảo vệ mục hiện tại. Các tệp và yêu thích nằm ngoài thao tác sửa queue. |
| Đổi thứ tự | Giữ và kéo tay nắm hoặc chọn Di chuyển lên/xuống trong menu mục. Phạm vi đổi thứ tự là phần sau mục hiện tại trong lượt này. Nếu ID mục hoặc ID neo không còn phù hợp, service từ chối thao tác. |
| Xóa các bài sắp phát | Xóa phần sau mục hiện tại trong lượt này. Giữ bài hiện tại và các mục đứng trước nó. Nếu đang Lặp tất cả, Media3 có thể phát lại phần giữ lại ở lượt sau. |
| Shuffle | Bật dùng thứ tự ngẫu nhiên Media3. Hàng đợi hiển thị thứ tự thực đang dùng. Tắt trả về thứ tự gốc. |
| Repeat Off / All / One | Kết thúc ở cuối lượt, quay đầu lượt, hoặc lặp mục hiện tại. Nút Tiếp vẫn chuyển mục trong chế độ Lặp một nếu còn mục kế. |
| Trước / Tiếp | Trước dùng ngưỡng của Media3 để về đầu bài hoặc mục trước. Tiếp dùng thứ tự hiện hành và quay vòng khi Lặp tất cả cho phép. |
| Khôi phục | Khôi phục queue, vị trí, Shuffle và Repeat ở trạng thái Pause. Bỏ qua URI không truy cập được. Nếu mất mục hiện tại, chọn mục hợp lệ đầu tiên tại vị trí đầu. |
| Lỗi đọc/codec | Hiển thị thông báo, giữ queue. Người dùng chủ động thử lại hoặc chọn mục khác. |

## Phiên video YouTube

IFrame dùng danh sách ID video đã tải từ nguồn người dùng vừa mở. Nút trước/sau thao tác với vị trí trong phiên, có bộ đếm và điều khiển gốc. WebView có thể yêu cầu người dùng nhấn Play sau khi chọn hoặc quay lại phiên. Video có lỗi hiển thị lý do nhận được, nút thử lại, các video kề nếu còn và lối mở YouTube. Phiên thuộc bộ nhớ, tách khỏi Timeline audio và snapshot cục bộ. [IFrame API](https://developers.google.com/youtube/iframe_api_reference)
