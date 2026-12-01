# Giao diện các màn hình

| Màn hình | Bố cục và hành vi |
| --- | --- |
| Home | Gọn logo và hành động cài đặt, ô tìm hình pill, spotlight YouTube có ảnh và CTA, shortcuts ngang, shelf ảnh ngang 158dp và danh sách nghe gần đây. Khi chưa có video mở được, CTA dẫn đến chủ đề khám phá |
| Search | Ô tìm Material bo góc và chip nguồn có trạng thái chọn xanh. Kết quả native ngang với ảnh vuông 60–62dp, tối đa hai dòng tên, metadata và chevron. Danh mục tuyển chọn có lối riêng. Loading dùng skeleton và progress, lỗi/trống dùng panel inline |
| SoundCloud | Gradient tối, tên bài và uploader, nhãn nguồn, Widget trong khung bo góc, thanh tiến độ, Phát/Tạm dừng và playlist. Chia sẻ và mở ngoài ở overflow debug |
| YouTube | Toolbar nguồn, tên video và kênh, IFrame trong vùng video, điều hướng phiên và Thử lại khi lỗi. Menu giữ thiết lập YouTube và đường mở ngoài trong debug. Phát/tạm dừng qua trình phát của YouTube |
| Local Full Player | Artwork vuông tới 312dp, tên lớn, seek và hàng shuffle/previous/Play/next/repeat. Nút Yêu thích có state thật từ Room khi track local có trong thư viện. Hàng đợi vẫn mở từ màn này |
| Mini Player | Dock trên tab, artwork, tên và nghệ sĩ, tiến độ xanh và điều khiển phát. Chạm phần thanh để vào Full Player |
| Library | Header lớn, số bài, nhập/làm mới và quyền truy cập. Hai khối playlist và vừa nghe. Bài gần nhất có thể phát lại bằng một lần chạm |
| Favorites | Header có số lượng, hàng nội dung dùng chung kiểu Track. Trạng thái trống có lối sang Thư viện hoặc Khám phá |
| Tab bar | Bốn mục có nhãn. Mục chọn xanh và có nền indicator. Màu và layout dùng chung trên các tab |

Artwork video và nhạc đến từ dữ liệu hiện có. Shell không chồng UI lên nội dung nhúng. YouTube tiếp tục hiển thị thương hiệu trong IFrame. Logo nguồn ở Home và Search đưa tới phần nội dung YouTube bên trong NgheNhac. [YouTube Branding Guidelines](https://developers.google.com/youtube/terms/branding-guidelines)
