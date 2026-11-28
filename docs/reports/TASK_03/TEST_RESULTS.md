# Kiểm thử TASK 03

**Môi trường:** Pixel_4 emulator, Android API 37, 27/11/2026.

## Build

| Ca | Kết quả | Bằng chứng |
|---|---|---|
| Debug và instrumentation APK | PASS | `assembleDebug` và `assembleDebugAndroidTest` thành công. Cài bằng ADB. |
| Unit test | PASS | 3 unit test hiện có về app, TrackKey và nhóm lỗi YouTube. |
| Instrumentation | PASS | `ExampleInstrumentedTest` chạy 1 test trên APK cuối. |
| Lint | PASS | 0 lỗi, 10 cảnh báo. Sáu đề xuất cập nhật dependency, JavaScript của IFrame, NestedWeights ở bố cục video ngang, MergeRootFrame cho attribution có binding, style Display hiện chưa dùng. |

## Emulator

| Ca | Kết quả | Bằng chứng |
|---|---|---|
| Home, nội dung thật và quota khi mở | PASS | HTTP 200, 8 mục Music cho VN trên APK có logging chart. Một lần mở Home gửi một request chart, không gửi search. Chọn card mở IFrame, Back giữ Home. |
| Khám phá V-pop, phân trang và đổi tab | PASS | Nhấn V-pop gửi truy vấn, 10 mục ở trang đầu và 19 mục riêng biệt sau trang hai. Đổi tab giữ 19 mục. |
| Kết quả quốc tế và phát video thực | PASS | Tìm “Faded”, phát Alan Walker qua IFrame. MP3 native chuyển sang PAUSED và IFrame báo unload khi Back. |
| Bộ lọc | PASS | Dùng Mới nhất và Dưới 4 phút, chọn lần lượt Video nhạc, Kênh và Playlist. Có kết quả thật sau mỗi lần gửi. |
| Kênh công khai | PASS | “Alan Walker - Topic” trả metadata, uploads báo 404. APK cuối dùng tìm theo ID, có video thật và mở một video đến IFrame ready. |
| Playlist công khai | PASS | Mở metadata và danh sách video, tải trang tiếp theo ở playlist đủ dài trong một lượt chạy. Lượt khác hiển thị mục “Private video” là không khả dụng. Back giữ Search. |
| Bộ nhớ phiên | PASS | Gửi lại cùng tìm kiếm playlist trong phiên, kết quả trả về mà bộ đếm search không tăng. |
| Lịch sử từ khóa | PASS | Sau khi khởi động lại, từ khóa vẫn có mặt. Xóa riêng một từ, xóa toàn bộ, kiểm tra gộp hoa/thường và nhấn để tìm lại với nhạc thiết bị. |
| Nhạc thiết bị và Mini Player | PASS | Tìm được MP3, sắp xếp theo thời lượng, đổi tab và đổi theme trong khi cùng bài vẫn phát. |
| Bàn phím, cỡ chữ, theme | PASS | Ở chiều rộng 320dp và font scale 1.3, ô nhập, nút tìm và tiêu đề kết quả vẫn thấy khi bàn phím mở. Có ảnh Dark và Light. |
| Lối tắt trên Home, nhập nhạc và menu | PASS | Mở Search, Library, Favorites và bộ chọn tệp Android. Chọn lại MP3 fixture qua SAF, thư viện hiển thị một hàng của bài. Bài yêu thích đã lưu vẫn có. Options Menu, SubMenu sắp xếp và ContextMenu của track đều mở được. |
| Mất mạng và khôi phục | PASS | Home và Search báo offline, không tăng số lượt Data API. Nhạc cục bộ phát được. Khi bật mạng lại, nhấn Thử lại tải được Home. |
| Quota/rate-limit trực tiếp, giới hạn 20 mục, thiết bị thật | NOT_TESTED | Dùng kiểm tra mã và unit test cho nhóm lỗi. Không chủ động làm cạn quota. |

Video, kênh và playlist trong các ca online đến từ API thật. MP3 “A Native Sample” là fixture audio tổng hợp đã nhập từ TASK 01. Bộ dữ liệu mẫu offline YouTube ở bản debug là nguồn riêng.

## Ảnh emulator

- [Trang chủ tối](screenshots/01-trang-chu-toi.png) · [Chủ đề](screenshots/02-chu-de.png) · [Kết quả Việt Nam](screenshots/03-ket-qua-viet-nam.png) · [Kết quả quốc tế](screenshots/04-ket-qua-quoc-te.png)
- [Bộ lọc](screenshots/05-bo-loc.png) · [Lịch sử](screenshots/06-lich-su.png) · [Kênh YouTube](screenshots/07-kenh-youtube.png) · [Playlist YouTube](screenshots/08-playlist-youtube.png)
- [Tìm kiếm giao diện sáng](screenshots/09-tim-kiem-sang.png) · [Trạng thái mất mạng](screenshots/10-trang-thai-mat-mang.png)
