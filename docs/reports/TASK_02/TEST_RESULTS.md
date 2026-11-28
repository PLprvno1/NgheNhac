# Kết quả kiểm thử TASK 02

**Ngày:** 27/11/2026. **Thiết bị:** Android Emulator Pixel_4, API 37. Smoke test dùng MP3 fixture `A Native Sample` có cover màu xanh, audio đã nhập ở TASK 01 và kết quả YouTube thật. Build dùng JDK Adoptium 25 có sẵn trong bộ nhớ Gradle sau khi phát hiện JRE mặc định thiếu `jlink`.

## Build và kiểm tra mã nguồn

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| `assembleDebug`, `assembleDebugAndroidTest` | PASS | Gradle build thành công, cài được APK ứng dụng và APK test. |
| `testDebugUnitTest` | PASS | 3 unit test hiện có. |
| `lintDebug` | PASS | 0 lỗi, 9 cảnh báo gồm 6 đề xuất cập nhật plugin/thư viện, 1 cảnh báo JavaScript của WebView IFrame, 1 cảnh báo drawable tương thích và 1 cảnh báo NestedWeights ở bố cục ngang. |
| Tài nguyên và dependency | PASS | Resource linking, ViewBinding, theme thường/tối/API 31 và resource vector build thành công. Danh sách dependency giữ theo TASK 01. |
| Hỗ trợ Preview trong resource | PASS | Kiểm tra XML, `tools:text`, `tools:listitem` và build các layout. |
| Android Studio Preview/Design và thao tác kéo-thả | NOT_TESTED | Thực tế trên emulator được kiểm tra riêng. |

## Android Emulator

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| `ExampleInstrumentedTest` | PASS | 1 instrumentation test xác nhận app context và package trên APK cuối. Cover MP3 được xác nhận trực tiếp trong smoke test UI. |
| Splash và Trang chủ | PASS | Cold start hiển thị nền tím với waveform rồi vào Trang chủ. Chip V-pop chỉ điền từ khóa. |
| Search, điều hướng và trạng thái | PASS | Lo-fi fixture xuất hiện và được giữ khi đổi tab. Nút xóa làm trống ô tìm kiếm. Kết quả YouTube còn sau Back và sau thao tác đổi theme trong Cài đặt. |
| Thư viện, Yêu thích và menu | PASS | Đọc bản nhạc đã nhập, mở ContextMenu bằng nhấn giữ, kiểm tra bài xuất hiện ở Yêu thích và chọn sắp xếp theo thời lượng qua Options Menu và SubMenu. |
| Native Audio và Mini Player | PASS | MP3 phát, tạm dừng, tua, đổi trước/sau. Mini Player và MediaSession phản ánh bài và trạng thái phát. |
| Settings, Sáng/Tối/Theo hệ thống | PASS | Màu sáng tồn tại qua force-stop và khởi động lại. Theo hệ thống phản ánh Android night mode ở cả hai chiều. |
| Đổi theme khi MP3 đang phát | PASS | MediaSession tiếp tục báo `PLAYING` cùng track. |
| YouTube IFrame dọc | PASS | Tìm “Faded” trả 10 kết quả. IFrame báo `ready`, `playing`, rồi `foreground left; unload` khi Back. |
| YouTube IFrame ngang | PASS | Dùng lại kết quả trong Search, xoay ngang và xác nhận trình phát sẵn sàng, panel nằm cạnh video. |
| Cỡ chữ lớn, bàn phím, khung lớn | PASS | Ở 320dp và font scale 1.3, Search giữ ô nhập, nút Tìm kiếm và tiêu đề kết quả trong vùng hiển thị khi bàn phím mở. Kiểm tra thêm Thư viện ở khung rộng hơn. |
| Android trước API 31, máy thật, toàn bộ luồng lỗi mạng | NOT_TESTED | Splash tương thích và nhánh lỗi đọc qua mã nguồn. |

## Mạng trong smoke test

| Lần | `search.list` | `videos.list` | Ghi nhận |
|---|---|---|---|
| 1 | HTTP 200, 1745 ms | HTTP 200, 108 ms | 10 kết quả. IFrame đã sẵn sàng. |
| 2 | HTTP 200, 1544 ms | HTTP 200, 85 ms | 10 kết quả. Phát thực tế và giải phóng IFrame sau Back. |

Tổng cộng 2 lượt truy vấn thật. Lượt thử ngang mở lại kết quả được giữ trong Search. Hai lượt chạy mạng thực hiện trước bản chỉnh khoảng trống cho bàn phím. Bản APK cuối chạy lại build, instrumentation, khởi động và tìm kiếm fixture. [Ảnh chụp giao diện](UI_UX_REVIEW.md)
