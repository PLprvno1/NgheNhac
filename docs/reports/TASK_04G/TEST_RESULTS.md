# Kiểm thử TASK 04G

Pixel_4 API 37, 28/11/2026. Dùng Android Emulator và bản debug đã cài cập nhật qua ADB. Không cài lại sạch.

| Ca kiểm thử | Kết quả | Quan sát |
| --- | --- | --- |
| Build debug và unit test | PASS | 12 unit test, 0 lỗi. Hai test kiểm tra chuẩn hóa truy vấn và năm test kiểm tra URL |
| Lint debug | PASS | 0 lỗi, 13 cảnh báo |
| Trang chủ → SoundCloud | PASS | Chip mở đúng màn Discovery. Bốn tab hiện có vẫn hiện trên Trang chủ |
| Danh mục và tìm kiếm | PASS | 32 mục, Nhạc Việt có 7 mục. Gõ `la lung` trả đúng Lạ Lùng. Unit test gồm trường hợp có dấu, nghệ sĩ, nhóm và playlist |
| Nhập/dán liên kết và tracking | PASS | Instrumentation dán clipboard theo thao tác, chuẩn hóa URL của Lạ Lùng và mở Widget ở READY |
| Link rút gọn chính thức | PASS | Link từ on.soundcloud.com chuyển đến bản Eradicate, Widget đọc đúng tên bài. Unit test chặn redirect sang host ngoài, profile, link riêng tư và HTTP |
| ACTION_SEND cold và warm | PASS | Nhận link từ Intent, hiện chỉ báo chia sẻ và chờ Play. Instrumentation kiểm tra khi local đang phát |
| Phát nhạc Việt và quốc tế | PASS | PLAY_PROGRESS tăng cho Lạ Lùng và Happier. Android xác nhận phiên AAudio media 48 kHz khi chạy playlist |
| Playlist | PASS | Free Music bắt đầu ở 0, Next sang 1, Previous về 0, chọn index 2, tự sang 3 sau FINISH. Hàng hiện tại cập nhật Wistful Rain |
| Playlist lớn | PASS | The World of Monstercat trả 89 mục vào RecyclerView. Mở danh sách và kiểm tra chỉ báo bài hiện tại |
| Preview | PASS | Không Thể Say có cờ preview, chỉ báo trên UI và kết thúc tự nhiên ở 29.753 ms. Màn hình hiện thời gian đã phát và thông báo kết thúc |
| Light/Dark | PASS | Đổi theme và tải lại Widget. Khôi phục thiết lập ban đầu |
| Lỗi link và chia sẻ từ host ngoài | PASS | URL không tồn tại hiện lỗi và nút Thử lại. Share ngoài SoundCloud bị từ chối |
| Vòng đời foreground | PASS | Widget bị tháo khi về Android Home. Quay lại READY, hiện **Phát tiếp từ 02:11**. Seek khôi phục 131.033 ms sau thao tác Phát |
| Điều phối local và Room | PASS | Share khi local phát làm local dừng. Media ID, hàng đợi snapshot và phiên bản/số dòng các bảng Room được kiểm tra trước/sau. Người dùng có thể phát lại local chủ động |
| YouTube đang phát → Share SoundCloud | PASS | IFrame phát trước. Share mở Widget, tiến độ bài SoundCloud tăng khi IFrame đã rời foreground và local tạm dừng |
| Manifest phân phối | PASS | Kiểm tra manifest tổng hợp release chỉ có Discovery và Share. Widget nằm trong debug |
| REST toàn danh mục | BLOCKED | Cần thông tin xác thực ứng dụng hợp lệ |
| Phát nền, Mini Player và notification SoundCloud | NOT_TESTED | Luồng được kiểm chứng chạy foreground với Widget nhìn thấy được |

Ba ca instrumentation đã qua gồm dán clipboard, Share khi local đang phát và chuyển từ IFrame đang phát. Hồ sơ build đã kiểm tra manifest release. Không có APK release hoặc AAB được tạo trong task.

## Ảnh Emulator

1. [Trang chủ có SoundCloud](screenshots/01-home.png)
2. [Discovery](screenshots/02-discovery.png)
3. [Nhạc Việt](screenshots/03-nhac-viet.png)
4. [Tìm kiếm danh mục](screenshots/04-catalog-search.png)
5. [Player đang phát](screenshots/05-vietnam-playing.png)
6. [Playlist](screenshots/06-playlist.png)
7. [Liên kết từ Share Intent](screenshots/07-share-intent.png)
8. [Preview](screenshots/08-preview.png)
9. [Dark Theme](screenshots/09-dark.png)
10. [Lỗi link](screenshots/10-error.png)
