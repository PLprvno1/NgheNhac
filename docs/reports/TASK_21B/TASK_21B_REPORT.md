# TASK 21B – Khám phá nhạc theo chủ đề

**Đã triển khai và cài lại Demo trên Pixel_4.** Home hiển thị “Hôm nay nghe gì?” với sáu ô hai cột, tiếp theo là “Khám phá hôm nay” và “Dành riêng cho bạn”. Bộ lọc Offline ẩn hai mục khám phá. Các lối tắt và mục cá nhân hóa cũ vẫn dùng dữ liệu của tài khoản đang hoạt động.

## Danh sách và chi phí

Khi người dùng mở một ô, `DiscoveryViewModel` đọc cache 24 giờ của riêng chủ đề trong `home_discovery_<chủ đề>`. Cache giữ permalink, tên bài, nghệ sĩ và artwork công khai. Khi cần tải, `SoundCloudSearchClient` xếp hạng kết quả theo truy vấn, đọc các trang từ cùng chỉ mục Tavily và bổ sung metadata qua oEmbed. `DailyDiscovery.merge` loại set, URL sai và trùng TrackKey; truy vấn thứ hai cùng chủ đề chỉ chạy nếu chưa đủ 12 bài. Giới hạn hiển thị là 20.

Giới hạn làm mới dùng chung với khám phá hằng ngày: cách nhau 10 phút, tối đa 4 lượt mỗi ngày. Sau lỗi tải tự động, chủ đề chờ 30 phút. Lỗi quota cũng đặt thời gian chờ chung. Lỗi mạng với cache cũ vẫn cho xem danh sách; lỗi khi chưa có cache hiện thông báo bằng tiếng Việt.

| Live trên Pixel_4 | Bài hợp lệ, duy nhất | Có artwork | Credit Tavily cho chủ đề |
|---|---:|---:|---:|
| Nhạc Việt | 18 | 18 | 1 |
| Chill & Thư giãn | 11 | 11 | 2 |

Ba request riêng của “Khám phá hôm nay” trên hồ sơ Khách mới thuộc luồng TASK 21A. Các ô chủ đề khác chưa gọi tìm kiếm khi chỉ hiển thị trên Home. [Log Tavily](logs/tavily.txt)

## Playback và dữ liệu

`MoodActivity` dùng `TrackAdapter` và `NativeTrackMenu` cho Favorites và menu playlist. Chạm một bài chuyển danh sách hiện tại và vị trí của đúng TrackKey cho `PersonalViewModel.playMixed`. Phát tất cả và Phát ngẫu nhiên cũng đi qua `MixedQueue`, giữ local-first, `NativePlayback` và service hiện có. Standard mở Widget cho bài SoundCloud online.

Đợt thử dùng hồ sơ Android tạm trên cùng Pixel_4. Khi bàn giao, hồ sơ chính có cùng checksum cho 37 file Room và SharedPreferences như trước khi cài bản thử. Demo trên thiết bị trùng SHA-256 của APK vừa build. [Kiểm tra trước](logs/account.txt) · [Bàn giao](logs/handoff.txt)

[Thay đổi theo file](CHANGELOG.md) · [Kết quả kiểm thử](TEST_RESULTS.md) · [Giới hạn](KNOWN_LIMITATIONS.md) · [Sử dụng](USER_ACTION_REQUIRED.md)
