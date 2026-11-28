# Thay đổi TASK 00B

## Cấu hình

- Tạo `youtube.local.properties` với property `youtube.apiKey` từ thông tin LAB được cung cấp. `git check-ignore` xác nhận quy tắc `/youtube.local.properties` và `git ls-files` không liệt kê tệp này. Giữ tệp mẫu, cơ chế Gradle đọc key và cấu hình release rỗng từ TASK 00.
- Manifest thêm `ACCESS_NETWORK_STATE` để báo mất mạng trước khi tiêu hao một lượt tìm kiếm. Package, SDK, Gradle và dependency giữ theo project hiện tại. Mọi Google API request dùng HTTPS, key trong header, Android package và SHA-1 lấy từ APK đang chạy. Kết nối không theo chuyển hướng.

## Mã nguồn

| Tệp | Thay đổi |
|---|---|
| `YouTubeSearch.java` | Tìm video ở thị trường VN, giới hạn Music, embeddable và syndicated, thêm phân trang theo yêu cầu và truy vấn `videos.list` theo lô. Thêm thời lượng, quyền nhúng và hạn chế VN. Ưu tiên thumbnail medium, fallback về default. Giới hạn log vào HTTP, mã lỗi và thời gian. |
| `YouTubeApiError.java` | Phân biệt key sai, API chưa bật, hạn chế package/chữ ký, hạn chế API, quota và rate limit từ error code. |
| `MainActivity.java` | Phân biệt tên video và kênh, hiển thị thời lượng và khả năng nhúng. Giữ kết quả trong bộ nhớ của Activity, tránh gọi trùng trong lúc tải và khi cùng từ khóa còn hiển thị. Hủy request khi đổi nguồn/từ khóa và bỏ callback cũ. Tải trang sau khi bấm nút, có fallback khi thiếu metadata. |
| `strings_poc.xml` | Thêm thông báo phù hợp cho lỗi mạng, timeout, xác thực, quota, quyền nhúng và phân trang. |
| `YouTubePlayerActivity.java`, `youtube-player.html` | Giải thích riêng mã lỗi của IFrame và log thời điểm dỡ player khỏi foreground. Giữ điều khiển và sự kiện IFrame để kiểm chứng playback. |
| `YouTubeApiErrorTest.java` | Unit test ánh xạ lỗi và điều kiện thử lại. |
| `YouTubeLiveSmokeTest.java` | Smoke test tìm kiếm và playback trên emulator. Chỉ chạy truy vấn thật khi truyền rõ cờ `liveYoutube=true`. |

TASK 00B vẫn dùng fixture riêng, các mẫu công khai, hộp đồng ý và nút mở trang YouTube. Luồng cục bộ giữ SAF và MediaPlayer. Báo cáo TASK 00 tiếp tục ở `docs/research/`.
