# TASK 14 – Search, Cache & Metadata Optimization

**Ngày:** 02/12/2026  
**Trạng thái:** PARTIAL. Tối ưu đã triển khai. Nghiệm thu live SoundCloud còn chờ cấu hình Tavily trên laptop.

## Baseline và môi trường

Đối chiếu TASK 11, 12A và 13 với checkout `D:\Android\NgheNhac`, baseline Git `8f7e91c`. Laptop dùng Temurin JDK 17, Android SDK cục bộ với API 37 và ADB. Pixel_4 đã khởi động, serial `emulator-5554`. Baseline Demo thiếu host Python 3.13. Đã cài CPython 3.13.15 qua uv, rồi truyền đường dẫn cho Chaquopy bằng tham số build. Lần đo trước/sau dùng Standard trên cùng AVD.

## Kết quả triển khai

- Search cục bộ chuẩn hóa tiếng Việt, chữ hoa/thường và khoảng trắng, xếp theo mức liên quan và giữ các tùy chọn sắp xếp. Hai bản thu khác TrackKey vẫn là hai mục.
- Search online hủy yêu cầu lỗi thời, dùng debounce ở lần gửi, phân trang và chống trùng, giữ dữ liệu đang xem khi trang sau lỗi và có làm mới thủ công. YouTube dùng được cache hợp lệ lúc mất mạng.
- SoundCloud phân trang tập kết quả Tavily hiện có và giới hạn oEmbed ở hai mục đầu mỗi trang. Metadata cache theo permalink. Artwork dùng bộ nhớ giới hạn, gộp tải trùng và loại callback từ view cũ.
- Dữ liệu cục bộ lấy metadata từ Room và MediaStore theo identity đã có. Không thay schema hoặc mã download, Media3 và thông tin xác thực.

## Kiểm thử và bàn giao

Demo và Standard build thành công. Mỗi profile đạt 68/68 unit test và 10/10 instrumentation trên Pixel_4. Lint mỗi profile có 0 lỗi, 11 cảnh báo. Demo đã cài lại và mở thành công. SHA-256 của APK trên Pixel_4 khớp APK Demo vừa build. [Kết quả kiểm thử](TEST_RESULTS.md) · [Đối chiếu APK](logs/handoff.json) · [Ảnh bàn giao](screenshots/demo-handoff.png)

Room giữ schema v3, kiểm tra toàn vẹn trả về `ok` và bảng nghiệp vụ trở lại số bản ghi baseline sau khi dọn fixture. Hai bảng hệ thống giữ nguyên nội dung. APK được cập nhật bằng `adb install -r` trên AVD hiện có. [Room trước](logs/room-before.json) · [Room sau](logs/room-after.json)

Benchmark live ghi nhận hai lần gửi mỗi APK chỉ tốn một lượt search và một lượt metadata. APK tối ưu cho 19 mục riêng biệt sau hai trang, cache nóng vẫn đáp ứng offline. Ca truy vấn mới khi offline hiện Retry mà không gửi API. Live SoundCloud Search báo thiếu cấu hình. Xem giới hạn của mẫu thời gian trong báo cáo hiệu năng. [Hiệu năng](PERFORMANCE_RESULTS.md) · [Bằng chứng](TEST_RESULTS.md)

Dừng tại TASK 14. [Các giới hạn](KNOWN_LIMITATIONS.md) · [Việc cần làm để nghiệm thu SoundCloud live](USER_ACTION_REQUIRED.md)
