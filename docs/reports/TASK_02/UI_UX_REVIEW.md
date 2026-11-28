# Đánh giá giao diện TASK 02

## Trước và sau

| Màn hình | TASK 01 | TASK 02 |
|---|---|---|
| Trang chủ | Tên app lặp, hai nút chiếm toàn chiều ngang, thứ bậc giữa nhóm chưa rõ. | Banner nhận diện, nhóm truy cập nhanh, chip thể loại điền từ khóa, gần đây đọc từ Room. |
| Tìm kiếm | Spinner và form cơ bản. | Search field có icon và Clear, chip nguồn, toolbar/branding, hàng cover có nguồn, kênh và thời lượng. |
| Thư viện / Yêu thích | Danh sách chức năng với cue trực quan ít. | Số bài thật, khu playlist, header phân cấp, trạng thái rỗng có lối đi, nút thao tác và long press đi cùng ContextMenu. |
| Native Player | Dãy nút và cover cơ bản. | Cover lớn, cấp chữ cho track/artist, điều khiển Material, thanh tiến độ mini-player và thời gian full player. |
| YouTube | Điều khiển bên dưới IFrame, ít metadata ngoài player. | Header Back, title/kênh khi có, điều khiển và trạng thái bên ngoài IFrame, bố cục ngang có panel riêng. |
| Cài đặt | Thông tin nguồn và vài thao tác. | Chọn theme, thông tin phiên bản, mở thư viện, quản lý quyền YouTube và mẫu công khai. |

## Bằng chứng từ emulator

- Trước: [Trang chủ](screenshots/before/home.png) · [Tìm kiếm](screenshots/before/search.png) · [Thư viện](screenshots/before/library.png)
- Sau: [Home Dark](screenshots/after/01-home-dark.png) · [Search Dark](screenshots/after/02-search-dark.png) · [Library Dark](screenshots/after/03-library-dark.png) · [Favorites Dark](screenshots/after/04-favorites-dark.png) · [Audio Dark](screenshots/after/05-audio-dark.png) · [YouTube Dark](screenshots/after/06-youtube-dark.png) · [Settings Dark](screenshots/after/07-settings-dark.png) · [Mini Player](screenshots/after/08-mini-playing.png) · [Home Light](screenshots/after/09-home-light.png)

Tên và cover của bài cục bộ thuộc dữ liệu tone kiểm thử TASK 01. Các mục YouTube lấy trực tiếp từ API trong smoke test.

## Minh chứng môn học

- XML mô tả các màn hình, hàng RecyclerView, toolbar, bottom navigation, menu, style và theme. ViewBinding nối Java vào layout.
- `HomeFragment.java` tạo các `Chip` thể loại bằng Java khi dựng màn hình, thêm vào ChipGroup và nối mỗi mục với thao tác điền từ khóa Search. `SearchFragment.java` cũng tạo Chip theo nguồn và build variant.
- Options Menu/SubMenu, ContextMenu, explicit/implicit Intent, Activity Result, RecyclerView và listener/observer tiếp tục được dùng trong luồng thật.
- Preview có `tools:listitem` cho RecyclerView, `tools:text` cho metadata và placeholder cover. Đây là kiểm tra tài nguyên và build. Thao tác kéo-thả trong Android Studio Layout Editor chưa có minh chứng trong Task này.
- Chưa hoàn thiện card album/playlist có nội dung duyệt được, thiết kế tương tác chi tiết cho các tính năng playback nâng cao và kiểm tra trên thiết bị thật.
