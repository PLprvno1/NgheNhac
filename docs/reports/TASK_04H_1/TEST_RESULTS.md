# Kiểm thử TASK 04H.1

Pixel_4 API 37, bản debug, 28/11/2026.

| Kiểm thử | Kết quả | Bằng chứng |
| --- | --- | --- |
| Không có bridge hoặc reverse 8766 | PASS | Đối chiếu tiến trình, cổng TCP Windows và ADB trước khi cài |
| HTTPS trực tiếp từ APK | PASS | Log Android có GET Usage và các POST Search HTTP 200. Thử từ tiến trình mới với cache rỗng |
| Kết quả, uploader và artwork | PASS | Ba từ khóa chính hiển thị kết quả native. Có cả artwork oEmbed và ảnh giữ chỗ |
| Phát bài ngoài danh mục 32 mục | PASS | Alan Walker – Faded do R3Z Music đăng. Widget READY, PLAY, tiến độ tăng tới 3.580 ms và luồng audio MEDIA hoạt động |
| Back và cache | PASS | Back giữ 18 kết quả. Yêu cầu cùng từ khóa ghi cache hit |
| Mất mạng và Thử lại | PASS | Tắt kết nối trên Emulator báo lỗi. Bật lại và bấm Thử lại trả 18 kết quả |
| Thiếu cấu hình API key | PASS | Build debug với giá trị rỗng, mở tìm kiếm và thấy thông báo thiếu khóa |
| Build và lint | PASS | 15 unit test, 0 lỗi lint, 13 cảnh báo. BuildConfig release có giá trị Tavily rỗng |
| Hết quota thật | NOT_TESTED | Giữ tài khoản trong hạn mức miễn phí. Có unit test cho ánh xạ lỗi quota |
| Điện thoại thật | NOT_TESTED | ADB chỉ có Pixel_4 |

## Ảnh Emulator

1. [Nơi Này Có Anh](screenshots/01-noi-nay-co-anh.png)
2. [HIEUTHUHAI](screenshots/02-hieuthuhai.png)
3. [Kết quả Faded và artwork](screenshots/03-faded.png)
4. [Widget đang phát](screenshots/04-widget-playing.png)
5. [Lỗi mất mạng](screenshots/05-mat-mang.png)
6. [Bản debug thiếu khóa](screenshots/06-thieu-khoa.png)
