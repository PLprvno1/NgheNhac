# Thay đổi TASK 21B

| File | Thay đổi |
|---|---|
| `ui/home/MusicMood.java` | Sáu chủ đề, mỗi chủ đề có hai truy vấn cùng ngữ cảnh, ngưỡng tìm bổ sung 12 bài, giới hạn 20 bài và TTL 24 giờ. |
| `ui/home/DiscoveryViewModel.java` | Dùng cùng client Tavily và oEmbed cho Home và danh sách chủ đề. Phân vùng cache qua khóa chủ đề, giữ budget làm mới chung, nhớ nguyên nhân lỗi và áp dụng backoff quota. Có thể tiếp tục lấy artwork khi quay lại sau khi đã rời màn hình trong lúc tải. |
| `ui/home/HomeFragment.java`, `res/layout/fragment_home.xml` | Thêm lưới hai cột, nối sáu nút với màn danh sách, đặt khám phá trước mục cá nhân hóa và cập nhật bộ lọc Offline. |
| `ui/home/MoodActivity.java`, `res/layout/activity_mood.xml`, `AndroidManifest.xml` | Màn danh sách nội bộ dùng `TrackAdapter`, `NativeTrackMenu` và `PersonalViewModel.playMixed`. |
| `res/values/moods.xml`, `res/drawable/ic_energy.xml` | Nhãn tiếng Việt, sáu màu nền, style nút dựa trên Design System và biểu tượng năng lượng. Năm ô còn lại dùng icon sẵn có. |
| `src/test/…/ui/home/MusicMoodTest.java` | Kiểm thử TTL qua nửa đêm và điều kiện tìm thêm dựa trên số permalink hợp lệ, duy nhất. |

Đường dẫn Java sản phẩm tính từ `app/src/main/java/com/example/nghenhac/`. Báo cáo, log và ảnh nằm trong `docs/reports/TASK_21B/`.
