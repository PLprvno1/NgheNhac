# Phiên YouTube

Danh sách phiên hiển thị bên dưới IFrame trong portrait và trong cột bên cạnh video ở landscape. Dữ liệu tối đa 25 video lấy từ kết quả hoặc danh sách đã tải. Mỗi mục hiển thị thumbnail, tiêu đề, kênh khi có, thứ tự và trạng thái bài hiện tại. Mở panel không gọi thêm YouTube Data API. Mã lỗi IFrame 100/101/150 đánh dấu mục không khả dụng trong Activity. Nút trước/sau chọn mục khả dụng kế cận đã biết.

Native shell điều hướng bằng `playVideoAt(index)` khi phiên đang phát và cue đúng index khi đang dừng. IFrame báo `getPlaylistIndex()` tại các sự kiện và native dùng index này để cập nhật metadata và panel. Khi video kết thúc, quyền chuyển mục thuộc IFrame, không có bộ đếm giả lập. IFrame vẫn hiện khi người dùng tương tác với danh sách. Rời foreground tháo player. Khi cùng Activity quay lại, mục đang chọn được cue cho lần bấm phát tiếp theo. Không lưu vị trí video, cache media hoặc metadata phiên dài hạn.

IFrame có `setShuffle`, `getPlaylist` và `setLoop`, trong đó loop chỉ lặp playlist. Bản này ghi NOT_SUPPORTED cho Shuffle và Repeat của YouTube vì chưa kiểm chứng ánh xạ danh sách native sau khi hoán vị hoặc vòng lặp playlist. Repeat One không được cung cấp trong phiên. [IFrame API](https://developers.google.com/youtube/iframe_api_reference) · [YouTube Developer Policies](https://developers.google.com/youtube/terms/developer-policies)
