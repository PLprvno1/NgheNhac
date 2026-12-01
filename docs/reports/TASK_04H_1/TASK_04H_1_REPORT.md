# TASK 04H.1 · Tìm kiếm SoundCloud trực tiếp trên Android

Ngày kiểm chứng 28/11/2026. Bản debug NgheNhac trên Pixel_4 API 37 gọi Tavily qua HTTPS và phát SoundCloud độc lập. Trước khi cài APK, cổng PC 8766 không có dịch vụ lắng nghe và ADB reverse 8766 đã vắng mặt. APK nhận kết quả trực tuyến mới, mở bài **Faded** từ danh sách và phát qua Widget với vị trí tăng tới 3.580 ms. Khi nhấn Back, danh sách vẫn còn.

| Truy vấn | Kết quả hiển thị |
| --- | ---: |
| Noi Nay Co Anh | 14 |
| HIEUTHUHAI | 12 |
| Alan Walker Faded | 18 |
| Marshmello Happier sau khi bật lại mạng và bấm Thử lại | 18 |

Đã kiểm tra ảnh bìa và thông tin người đăng trên kết quả. Bản debug thiếu khóa hiện thông báo cấu hình. Khôi phục bản debug có khóa sau phép thử. Không tạo APK release. Điện thoại thật ở trạng thái NOT_TESTED vì ADB chỉ có Emulator.

[Kiến trúc](STANDALONE_ARCHITECTURE.md) · [Kiểm thử và ảnh](TEST_RESULTS.md) · [Sử dụng API](API_USAGE.md) · [Cách demo](USER_ACTION_REQUIRED.md)
