# SoundCloud API và Widget

Đối chiếu tài liệu ngày 28/11/2026.

| Phương án | Điều kiện | Mục đích |
| --- | --- | --- |
| Widget HTML5 | URL công khai và nội dung được phép nhúng | Phát ngay trong WebView hiển thị, có branding và điều khiển qua JavaScript |
| oEmbed | Biết URL bài, playlist hoặc hồ sơ nghệ sĩ | Trả mã nhúng, tiêu đề, uploader và thumbnail nếu có |
| Tìm kiếm chính thức | Mở SoundCloud Search bằng Intent | Tìm nhạc Việt hoặc quốc tế trên SoundCloud rồi sao chép URL công khai |
| REST chính thức | Ứng dụng đã đăng ký, thông tin xác thực hợp lệ và quyền tương ứng | Tìm track/playlist, đọc dữ liệu và phát bằng player riêng khi bài cho phép |

Widget và oEmbed công khai chạy với ngân sách 0 đồng và không cần đăng nhập trong các mẫu đã phát. Tìm kiếm bên trong NgheNhac bằng REST ở trạng thái **BLOCKED** trong phạm vi này. Đăng ký mới Client ID và Client Secret cần Artist Pro. API dùng OAuth 2.1, với PKCE cho luồng authorization code. Client Secret phải nằm ở phía máy chủ trong phương án có sử dụng bí mật ứng dụng. [Widget API](https://developers.soundcloud.com/docs/api/html5-widget) · [oEmbed](https://developers.soundcloud.com/docs/oembed) · [SoundCloud Search](https://help.soundcloud.com/hc/en-us/articles/115003568168-Search-on-SoundCloud) · [Đăng ký API](https://developers.soundcloud.com/docs/api/register-app) · [API Guide](https://developers.soundcloud.com/docs/api/guide)

Phát native qua Media3 là **CONDITIONAL**. Phải có quyền REST hợp lệ, nhận URL stream chính thức và tôn trọng quyền phát từng track dạng playable, preview hoặc blocked. SoundCloud mô tả AAC qua HLS cho stream chính thức và giữ đường preview cho nội dung tương ứng. Cần kiểm chứng HLS, hết hạn URL, lỗi truy cập và việc ghi nguồn trước khi nối vào player. [API Guide](https://developers.soundcloud.com/docs/api/guide#playing) · [Chuyển đổi AAC HLS](https://developers.soundcloud.com/blog/api-streaming-urls/)

PoC dùng iframe do SoundCloud cung cấp, giữ logo, artwork và uploader, kèm liên kết mở lại trang nguồn. Các giới hạn của người đăng và khu vực được xử lý trong Widget. [Terms of Use](https://developers.soundcloud.com/docs/api/terms-of-use) · [Buttons & Logos](https://developers.soundcloud.com/docs/api/buttons-logos)
