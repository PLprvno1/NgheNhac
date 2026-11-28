# Thay đổi TASK 03

- Viết lại `fragment_home.xml` và `HomeFragment.java`. Thêm `HomeViewModel`, nhóm chủ đề tạo bằng Java, card nổi bật cuộn ngang và lối tìm kiếm, nhập nhạc, thư viện, yêu thích.
- Nâng cấp `fragment_search.xml`, `SearchFragment` và `SearchViewModel` với lịch sử, gợi ý, lọc loại nội dung, thời lượng, sắp xếp và phân trang. `SearchRequest` mang tùy chọn tìm video.
- Thêm `SearchHistory`, cập nhật quy tắc sao lưu và thông báo quyền riêng tư.
- Thêm `OnlineCollectionActivity`, ViewModel, thẻ nội dung tái dùng, bố cục chi tiết kênh/playlist và thành phần attribution.
- Mở rộng `YouTubeSearch` và `YouTubeMusicProvider`, thêm `YouTubeOptions`, `YouTubeCollection`, `YouTubeSession` và `YouTubeFailure`. `TrackAdapter` xử lý mục video không khả dụng. `Ui` mở video qua luồng playback hiện tại và tải thumbnail kênh từ host hình ảnh của YouTube.
- Dùng lại palette, style, khoảng cách và biểu tượng TASK 02. Thêm chuỗi tiếng Việt và kích thước card. Sửa cảnh báo drawable tương thích ở Cài đặt và bỏ tài nguyên Trang chủ/Search đã được thay thế.
- Dependency, Room schema 1, application ID, chữ ký debug và cấu hình Google Cloud theo TASK 02.
