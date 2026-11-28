# TASK 03 – Khám phá nhạc và tìm kiếm nâng cao

**Ngày kiểm thử:** 27/11/2026
**Trạng thái:** COMPLETED

## Các chức năng đã triển khai

- Trang chủ có một nhóm video nhạc nổi bật từ YouTube cho khu vực Việt Nam, 12 chủ đề theo thị trường, thể loại, tâm trạng và hoạt động, cùng các bài nghe gần đây từ Room. Lối tắt dẫn đến Tìm kiếm, Thư viện, Yêu thích và trình chọn tệp nhạc.
- Nhấn chủ đề chạy truy vấn tương ứng trong Search. Tìm kiếm hỗ trợ video nhạc, kênh, playlist hoặc nhạc trên thiết bị. Có lọc thời lượng video, sắp xếp và tải thêm theo yêu cầu.
- Lịch sử giữ tối đa 20 từ khóa, cho phép tìm lại, xóa từng mục và xóa toàn bộ. Từ khóa lưu trên thiết bị.
- Kênh và playlist công khai có màn chi tiết, video phân trang và lối mở YouTube. Kênh có đường dự phòng tìm video theo ID khi danh sách uploads không truy cập được. Playlist báo mục đã xóa hoặc riêng tư khi video không còn trả metadata công khai.
- Giao diện kế thừa Material 3 của TASK 02. ViewModel giữ state khi đổi tab và đổi theme. Room schema 1 tiếp tục phục vụ thư viện, nghe gần đây và yêu thích, Media3 tiếp tục phát nhạc cục bộ. [Kiến trúc](DISCOVERY_ARCHITECTURE.md) · [Changelog](CHANGELOG.md)

## Kết quả

Build debug, 3 unit test và 1 instrumentation test đạt. Lint báo 0 lỗi, 10 cảnh báo. Smoke test trên Pixel_4 xác nhận kết quả V-pop phân trang, Tìm kiếm giữ kết quả khi đổi tab và đổi theme, playlist có mục video riêng tư, và video YouTube chạy qua IFrame khi nhạc native đã tạm dừng. Search vẫn thấy được cả ô nhập và kết quả ở chiều rộng 320dp, font scale 1.3. Mất mạng có thông báo và nút thử lại, còn thư viện cục bộ phát bình thường.

App ghi nhận **9 lượt `search.list`** và **21 lượt Data API thuộc nhóm quota dùng chung**. Chi phí phát sinh **0 đồng**. Có 10 ảnh chụp trực tiếp từ emulator. [Số lượt API và quota](API_USAGE.md) · [Kết quả kiểm thử và ảnh](TEST_RESULTS.md)

## Giới hạn

Trang chủ là danh sách Music mà API phục vụ ở khu vực Việt Nam. Nội dung và khả năng phát IFrame có thể thay đổi theo khu vực, người đăng và thời điểm. Kênh hoặc playlist có thể giới hạn nội dung công khai. Bộ lọc thời lượng dùng khoảng do API xác định. Các nhãn Lyrics, Live, Remix, Cover hoặc Karaoke chưa được dùng làm bộ lọc riêng vì API không có metadata nhất quán cho các loại này. Kiểm thử giao diện dùng emulator.

## Đề xuất TASK 04

Ưu tiên hàng đợi phát nhạc cục bộ qua Media3. Kiểm tra thêm vào hàng đợi, đổi thứ tự, xóa mục, bài hiện tại và đồng bộ Mini Player. Dùng TrackKey hiện có để định danh. Luồng phát YouTube tiếp tục qua IFrame.
