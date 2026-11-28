# Kiến trúc khám phá

## Trang chủ

`HomeFragment` dựng chip từ danh mục chủ đề và hiển thị tối đa bốn bài gần đây từ `LibraryViewModel` và Room. Nhấn chip chuyển sang Search, đặt nguồn YouTube và gửi một tìm kiếm theo thao tác này. Lịch sử từ khóa bỏ qua truy vấn có sẵn của chip chủ đề.

`HomeViewModel` gắn với MainActivity. Sau khi người dùng đồng ý dùng YouTube, lần đầu hiển thị Home tải một trang Music cho Việt Nam. Khi chưa có đồng ý, Home hiện nút bật. Khi nguồn báo rỗng hoặc chart không khả dụng, các chip chủ đề vẫn hoạt động. Lỗi kết nối hoặc máy chủ có nút Thử lại. Danh sách video nổi bật cuộn ngang và mở trình phát theo thông tin khả năng nhúng.

## Tìm kiếm

`SearchViewModel` giữ nguồn, bộ lọc, truy vấn cuối, trang kế tiếp và kết quả trong phạm vi MainActivity. Fragment quan sát theo view lifecycle. Yêu cầu mới hủy tín hiệu mạng cũ. ViewModel bỏ qua kết quả trễ của tín hiệu đã bị thay thế. Nhập ký tự, đổi nguồn, loại nội dung hoặc bộ lọc đợi người dùng nhấn Tìm kiếm hoặc IME Search. Khi mở bàn phím, app nhường chỗ cho kết quả bằng cách ẩn thanh điều hướng, mini-player và các nhãn phụ.

`MusicRepository` tiếp tục xử lý video/nhạc thiết bị. `YouTubeMusicProvider` sử dụng các endpoint chính thức. Lọc thời lượng chỉ áp dụng với video. Nhạc thiết bị đọc MediaStore/SAF, có sắp xếp tên, nghệ sĩ hoặc thời lượng. Fixture ở bản debug có nhãn và tách khỏi dữ liệu trực tuyến thật.

## Kênh và playlist

`YouTubeCollection` chứa kiểu, ID, tiêu đề, kênh và thumbnail, cùng mô tả hoặc số video nếu có. Kênh và playlist giữ kiểu định danh riêng. Video tiếp tục dùng `MusicTrack`. Nhấn kết quả mở `OnlineCollectionActivity` bằng Explicit Intent và ID. ViewModel của màn chi tiết dùng `channels.list` lấy uploads ID hoặc `playlists.list` lấy metadata, rồi gọi `playlistItems.list` và làm giàu theo lô `videos.list`. Kênh có đường dự phòng tìm theo ID khi uploads không truy cập được. Trang tiếp theo tải theo thao tác người dùng. Các mục video thiếu metadata công khai sau batch được đánh dấu không khả dụng.

IFrame Player hiện có sở hữu phát video và dừng khi rời foreground. Hành động mở video có xét khả năng nhúng, giới hạn khu vực và lối mở YouTube. NativeAudio dùng chung hàm tạm dừng cho IFrame và video mở ngoài app.

## Lịch sử và quota

`SearchHistory` dùng SharedPreferences riêng, tối đa 20 từ khóa đã thực hiện, mới nhất trước, gộp chữ hoa/thường, xóa từng mục hoặc toàn bộ. Lịch sử từ khóa được loại khỏi sao lưu cloud và chuyển thiết bị. Room dùng schema 1.

`YouTubeSearch` và `YouTubeSession` tập trung HTTP, timeout, xác thực như TASK 00B và đếm lượt gửi theo endpoint. Khóa phiên là URI tham số. Các luồng đồng thời cùng URI chờ một request đang chạy. Cache trong bộ nhớ giữ tối đa 40 response, mỗi mục dùng lại tối đa 15 phút. Tín hiệu hủy ngắt kết nối. Rút quyền YouTube xóa cache phiên. [Chi tiết API](API_USAGE.md)
