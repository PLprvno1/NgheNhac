# UI audit trước chỉnh sửa — 29/11/2026

Đã mở bản TASK 08 trên Pixel_4 API 37. Ảnh trước sửa nằm trong screenshots/before; nhãn thực và phép đo được lưu ở máy dev rồi chọn lọc vào log. Không reset Git hoặc dữ liệu.

| Màn | Quan sát thực tế | Ảnh hưởng | Cách sửa dự kiến | Xác nhận |
|---|---|---|---|---|
| Home | Yêu thích/Recent có nhiều lối vào cùng khu vực; bốn mix và các shortcut chiếm gần hết màn đầu | Vừa | Quick Access bốn mục, gom các Smart Playlist qua bộ chọn, đưa Wrapped/discovery sau nội dung nghe | Ảnh sau và điều hướng đủ mọi mix |
| Library | Quét, tải xuống và thống kê xếp ngang hàng nội dung; nút nhập/refresh lớn phía trên | Vừa | Giữ bộ sưu tập ở danh sách; chuyển công cụ sang overflow/SubMenu | Mở công cụ qua menu, nội dung playlist dễ thấy hơn |
| Settings | Stack Android/Java/Media3 ở panel đầu, video thử trong luồng thường; nhóm cá nhân hóa chưa có tiêu đề | Vừa | Chia nhóm, About/licenses, Developer Tools riêng debug | Không còn nút thử trên màn chính, SoundCloud vẫn có |
| Search | Mặc định YouTube, nhãn “Nhạc cục bộ” khác phần còn lại | Nhẹ | SoundCloud trước trong debug; chuẩn hóa Thiết bị; giữ explicit search | Không request theo ký tự; source selector đúng |
| Download Manager | Bốn nút toàn chiều ngang; action “Nghe offline” làm title bài dài bị bó hẹp | Vừa | Hai hàng hành động, tách action khỏi metadata | Title và nút dùng được ở 320dp/1.3x |
| Danh sách | Card bo lớn, cách hàng nhiều; thao tác Favorite kích bind lại artwork | Vừa | Row gọn, payload cập nhật trạng thái, cache artwork ngắn hạn | Cuộn và đổi trạng thái không nhấp nháy artwork |
| Chuyển tab | Fade mặc định dài; ảnh chụp trong chuyển cảnh thấy nội dung hai tab chồng nhau | Nhẹ | Fade 180ms, nền opaque từng fragment | Chuyển tab và scale animation 0 |
| Player local | Đã có artwork lớn, progress, controls và menu Audio Tools; không có hàng nút debug | Đang tốt | Giữ nghiệp vụ; giảm title về screen typography và kiểm tra màn hẹp | Phát/seek/next/back/theme |
| Wrapped | Có kỳ và phạm vi dữ liệu, story dùng chữ lớn cho cả phần mô tả | Nhẹ | Tách tiêu đề/số liệu/phần mô tả; resource hóa chuỗi | Light, font lớn, các trang và PNG |
| Artwork (source review) | Ui.cover đọc lại metadata/network khi bind, mạng decode không downsample | Vừa | Cache RAM giới hạn/TTL, downsample, bỏ callback khi recycle | Kiểm tra ảnh đúng bài, áp lực bộ nhớ và phép đo |
| Library refresh (source review) | Main.onResume và LibraryFragment.onResume đều gọi scan; không gộp job đang chạy | Vừa | Gộp job và refreshIfStale ngắn khi quay lại; manual/media refresh vẫn thật | Refresh/scanner/new file vẫn cập nhật |

Cold launch Offline trước sửa: am start -W TotalTime 2437 ms. Gọi lại Activity đang ở foreground: TotalTime 0 ms (không gọi đây là warm startup độc lập). PSS 96647 KB. Hai lần swipe: 29 frames, 18 janky; chỉ là mẫu nhỏ trên software GPU, không dùng để tuyên bố phần trăm cải thiện.

Các mục chưa quan sát ở audit này (TalkBack, URI bị thu hồi, hết dung lượng, runtime arm64) không được xem là lỗi đã xác nhận. SoundCloud pause và YouTube phát thật sẽ được kiểm tra ở lượt hồi quy, không kết luận lỗi từ timeout automation của TASK 08.

## Đối chiếu triển khai cuối
Fade180ms đã áp dụng; không thêm nền opaque toàn fragment để tránh overdraw. Giữ màu nền theme.
Search landscape phát hiện sau baseline: chrome chiếm viewport; đã sửa layout-land Main/Search và kiểm lại.
Swipe font lớn thất bại do bắt đầu trên Mini Player; không coi là lỗi app không cuộn được.
before/library-navigation.png là Library sau điều hướng, không phải local Player.
