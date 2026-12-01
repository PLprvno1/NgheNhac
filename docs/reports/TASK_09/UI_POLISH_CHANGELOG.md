# Thay đổi giao diện
- **Home:** 4 ô Quick Access gọn, Continue trước các vùng khám phá, Smart Playlist qua chooser; preview list giao cuộn cho parent.
- **Search:** thứ tự SoundCloud/YouTube/Thiết bị trong debug, tìm chủ động, normalize dấu chỉ với local search; giữ enum/source identity. Landscape có input/nút tìm/filter cùng hàng, kết quả còn viewport.
- **Main:** landscape Mini bên trái và bốn tab bên phải một strip; khi không có Mini thì nav dùng toàn chiều ngang. IME vẫn ẩn nav.
- **Library:** bộ sưu tập và playlist ở vùng nội dung, submenu công cụ lưu trữ; refreshIfStale chỉ cho resume, manual/media vẫn refresh thật.
- **Player:** title 26sp, tối đa ba dòng với local; giữ artwork, seek/controls/menu; tránh setText/icon giống nhau mỗi tick. Widget chỉ đổi lớp native UI.
- **Danh sách:** row trong suốt/gọn, artwork 60–62dp, radius10, Favorite payload; hủy callback cover khi recycle.
- **Queue/personal rows:** DragHandleView xử lý drag và performClick có thể truy cập.
- **Downloads:** bốn action chia hai hàng, metadata không bị action ép hẹp, trạng thái chưa hoàn tất rõ.
- **Settings/About:** nhóm chức năng, theme xếp dọc trên màn hẹp/font lớn; phiên bản thật, logo NgheNhac, privacy/source credits và license.
- **Wrapped:** số liệu/mô tả có cấp chữ, span tương đối theo sp; trường hợp không có thời gian nghe không tự gán ngày đầu tiên.

Thêm layout-land cho Main/Search; không thay engine. Các file chính: MainActivity, Ui, TrackAdapter, LibraryViewModel, HomeFragment, LibraryFragment, SearchFragment, SettingsActivity, AboutActivity, WrappedActivity; resources tương ứng và Task09UiTest. Source baseline đã được lưu trước sửa để phân biệt với các thay đổi từ TASK trước.
