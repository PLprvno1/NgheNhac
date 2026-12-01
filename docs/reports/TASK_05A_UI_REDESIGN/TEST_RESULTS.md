# Kết quả kiểm thử TASK 05A

Bản debug chạy trên Android Emulator Pixel_4, API 37, 1080 × 2280. APK debug được cài đè qua ADB để giữ dữ liệu ứng dụng.

| Kiểm tra | Kết quả |
| --- | --- |
| Gradle `assembleDebug`, `testDebugUnitTest`, `lintDebug` | Thành công. Unit test 15/15. Lint 0 lỗi, 12 cảnh báo |
| Home và điều hướng | Spotlight có artwork và tên từ dữ liệu thực. Thanh điều hướng hiện đủ bốn nhãn. Mở được Search, Thư viện và Yêu thích |
| SoundCloud Search | Tìm `Alan Walker Faded` và nhận 17 kết quả native. Chọn một bài mở đúng SoundCloud Widget |
| SoundCloud playback | Widget sẵn sàng rồi phát. Sự kiện tiến độ ghi nhận 3,529 giây và Android ghi nhận phiên âm thanh đang hoạt động |
| YouTube Search và playback | Tìm `Alan Walker Faded`, chọn `Alan Walker - Faded`. IFrame chuyển từ `ready` sang `playing` và Android ghi nhận phiên âm thanh đang hoạt động |
| Library, Local Full Player và Mini Player | Phát một tệp nhạc trên emulator. Android ghi nhận phiên âm thanh. Mini Player mở đúng Full Player. Full Player hiện ảnh, tên, thời gian, seek và nút Phát/Tạm dừng. Lệnh tạm dừng đổi nhãn nút thành Phát |
| Tìm kiếm trống | Truy vấn cục bộ không khớp hiển thị trạng thái “Không tìm thấy kết quả phù hợp” trong màn hình |
| Favorites và Hàng đợi | Tim trên Full Player đổi từ Thêm sang Bỏ khỏi Yêu thích. Bấm lại đã phục hồi trạng thái ban đầu. Hàng đợi hiển thị đúng bài đang phát trong phiên |
| Dark UI và nút mở ngoài | Đối chiếu chín ảnh thực tế. Khung app sử dụng nhất quán màu nền tối và bỏ nút mở ngoài trên bề mặt phát chính. Kiểm soát trong IFrame và Widget vẫn xuất hiện theo nhà cung cấp |

Lần tự động hóa đầu tiên bỏ lỡ nút phát nằm trong IFrame và thao tác đọc UI ở Local Full Player khi tiến độ đang cập nhật. Lượt kiểm tra lại xác nhận phát được ở cả hai màn.

Phạm vi kiểm tra là smoke test trên emulator. Âm thanh được xác nhận qua trạng thái phát và phiên audio của Android. Đầu ra loa vật lý, theme sáng, định tuyến lỗi mạng hoặc khóa API và kiểm thử stress chưa được kiểm tra trong lượt này.
