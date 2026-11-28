# TASK 02 – Design System và nền tảng giao diện

**Trạng thái công việc:** COMPLETED  
**Ngày kiểm thử:** 27/11/2026

## Kết quả triển khai

- NgheNhac có logo dạng sóng âm, adaptive icon, icon tương thích launcher cũ và splash đồng bộ. Tài nguyên Java/XML dùng màu tím làm màu nhấn, hai bảng màu sáng/tối, kiểu chữ phân cấp và artwork dự phòng.
- Cài đặt hỗ trợ Theo hệ thống, Sáng và Tối. App áp dụng lựa chọn khi khởi động, lưu qua lần đóng tiến trình và cập nhật thanh hệ thống theo theme. Khi nhập tìm kiếm, app nhường chiều cao của thanh điều hướng và mini-player cho kết quả.
- Trang chủ có lối tắt tới thư viện, yêu thích và chip thể loại tạo bằng Java. Tìm kiếm có nút xóa, bộ chọn nguồn, ảnh kết quả, tình trạng tải, thử lại và tải thêm. Thư viện và Yêu thích dùng dữ liệu và số lượng thực từ Room.
- Mini Player hiển thị ảnh, bài, nghệ sĩ, tiến độ và thao tác khả dụng. Audio Player mở cover lớn với seek, play/pause và trước/sau. YouTube Player hiển thị video qua IFrame có điều khiển chuẩn, hỗ trợ bố cục ngang và giải phóng IFrame khi rời màn hình.
- Các thành phần dùng lại gồm style chữ và nút, Track Item, panel playlist, heading, Search Bar, Source Chip, Settings Item, artwork dự phòng, mini-player và trạng thái tải/rỗng/lỗi. Chuyển tab, mini-player, ảnh bìa và số lượng yêu thích có hiệu ứng ngắn. Chi tiết tại [Design System](DESIGN_SYSTEM.md) và [Changelog](CHANGELOG.md).

## Build và kiểm thử

Build debug, build APK instrumentation, unit test và lint chạy thành công. Lint báo 0 lỗi và 9 cảnh báo. Pixel_4 API 37 chạy qua tìm kiếm fixture và YouTube, phát MP3 cục bộ, seek, trước/sau, Yêu thích và các menu. Track native tiếp tục phát trong lúc đổi giao diện. Tìm kiếm giữ kết quả khi chuyển tab và đi qua Cài đặt. [Kết quả kiểm thử](TEST_RESULTS.md) · [Đánh giá giao diện và ảnh](UI_UX_REVIEW.md)

## Phạm vi kiểm chứng và chi phí

Kiểm thử trực tiếp trên emulator. Bố cục Preview được rà ở mức mã nguồn và build tài nguyên. Android Studio Layout Editor và thiết bị vật lý chưa được kiểm thử. Khu playlist hiển thị trạng thái hiện tại của thư viện. Duyệt album và quản lý playlist có dữ liệu là phần tiếp theo.

Chi phí phát sinh 0 đồng. ADB ghi nhận 2 lượt `search.list` và 2 lượt `videos.list`, đều HTTP 200. Theo bảng hiện hành của Google, mức sử dụng được tính là 2 đơn vị trong bucket Search Queries riêng và 2 đơn vị trong quota dùng chung. Số lượt gọi lấy từ log emulator. [YouTube Data API Quota Calculator](https://developers.google.com/youtube/data/determine_quota_cost)

## Đề xuất TASK 03

Ưu tiên tạo, đổi tên, xóa playlist cục bộ và thêm hoặc bỏ bài đã nhập, sau đó nối khu playlist trong Thư viện tới màn hình chi tiết. Dùng TrackKey để định danh bài và chuẩn bị migration Room khi cần thêm bảng. Kiểm tra dữ liệu tạo từ TASK 01 trước khi chuyển schema.
