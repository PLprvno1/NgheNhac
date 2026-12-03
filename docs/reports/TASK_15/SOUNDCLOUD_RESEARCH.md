# Nghiên cứu SoundCloud – TASK 15

## Tài liệu chính thức đã đọc (02/12/2026)
- [Backstage: API streaming URLs](https://developers.soundcloud.com/blog/api-streaming-urls) (cập nhật 15/09/2025):
  - Thêm `hls_aac_160_url` (ưu tiên) và `hls_aac_96_url` (dự phòng).
  - Gỡ `http_mp3_128_url`, `hls_mp3_128_url`, `hls_opus_64_url` từ 31/12/2025; giữ `preview_mp3_128_url`.
  - [Release 08/2026](https://github.com/soundcloud/api/releases) xác nhận `/tracks/{track_urn}/streams` không còn trả `http_mp3_128_url`.
  - OpenAPI hiện tại chưa liệt kê `hls_aac_96_url`, nên tài liệu và schema chưa khớp nhau.
- [API Guide](https://developers.soundcloud.com/docs/api/guide):
  - Dùng OAuth 2.1, token lấy tại `secure.soundcloud.com/oauth/token`.
  - `client_credentials` chỉ chấp nhận HTTP Basic, giới hạn 50 token mỗi 12 giờ cho mỗi app và 30 token mỗi giờ cho mỗi IP.
  - Không được lộ client secret trong code phía client.
- [Register app](https://developers.soundcloud.com/docs/api/register-app): tự đăng ký app cần gói **Artist Pro**.
- [Terms of Use](https://developers.soundcloud.com/docs/api/terms-of-use):
  - Phải ghi nguồn cho uploader và SoundCloud, có link về track.
  - Không xây dịch vụ streaming tổng hợp thay thế SoundCloud.
  - Không cho lưu file hoặc nghe offline.
  - Không dùng nội dung mà uploader chưa bật truy cập API.

## Phương án và kết quả

| Phương án | Trạng thái | Căn cứ |
|---|---|---|
| A. Official Stream API (`/resolve`, `/tracks/{urn}/streams`) | **BLOCKED** (thiếu credentials) | Gọi không token trả HTTP 429 (E3). Cần client đã đăng ký (Artist Pro) và secret đặt phía server. Không mua gói, không dùng credentials của app khác. |
| B. NewPipeExtractor | Không chọn | Cùng cơ chế với C nhưng GPL-3.0, cần thêm dependency Java lớn, và vẫn còn issue SoundCloud chưa đóng. Probe TASK 04B có sẵn trong `app/src/debug/tools/newpipe-probe`. |
| **C. yt-dlp (Chaquopy) hiện có** | **PASS, đã triển khai** cho Demo | Full AAC HLS 160k cho track `ALLOW`. SNIP và BLOCK bị nhận diện đúng (E1, E2, E4). |
| D. Provider/resolver từ repo tham khảo | Chỉ tham khảo | Xem GITHUB_PROJECT_COMPARISON. Không có license phù hợp hoặc cần secret/cookie. |
| E. Backend giữ secret (client_credentials) | Chưa cần, ghi lại làm đường hợp chuẩn | Cần credentials và máy chủ. Mô tả bảo mật trong USER_ACTION_REQUIRED. |
| F. Hybrid Native + Widget | **Đã triển khai** | Thứ tự local → native → Widget foreground theo lựa chọn của người dùng (xem SOURCE_CAPABILITY_MATRIX). |

## Điểm cần nêu rõ về quyền truy cập
- Phương án C **không dùng credentials được cấp cho NgheNhac**. Resolver đọc `client_id` công khai trong JavaScript của chính trang soundcloud.com. Đây là cơ chế mà NewPipe, yt-dlp và một số dự án khác đang dùng, và cũng là cơ chế web player dùng cho khách ẩn danh. Không có tài khoản, cookie, OAuth token hay client id hardcode.
- Hệ thống không vượt DRM, paywall hay giới hạn truy cập:
  - Track `SNIP` (Go+, chỉ nghe thử 30 s), `BLOCK`, private hoặc secret link đều bị từ chối.
  - Định dạng `encrypted`/`ctr-`/`cbc-` bị loại.
  - Endpoint download gốc không bao giờ được gọi.
- Tuy vậy, đây là API nội bộ (api-v2), không phải API công khai có hợp đồng. Điều khoản API của SoundCloud cũng hạn chế ứng dụng streaming tổng hợp. Vì vậy tính năng chỉ có trong **Demo debug cho đồ án phi thương mại**: release luôn tắt, Standard không có, và có thể tắt bằng `-PsoundcloudNativeStream=false`. Phương án hợp lệ cho bản phân phối là A+E.
- Ghi nguồn: item có album "SoundCloud", hiển thị tên uploader và artwork của SoundCloud. Full Player native chưa có nút mở lại trang track (xem KNOWN_LIMITATIONS).

## Nguyên nhân HTTP 401 trước đây
401 ở TASK 09D/09E đến từ **endpoint download gốc** `/tracks/{id}/download`. Endpoint này đòi đăng nhập, kể cả khi uploader bật tải. Đây không phải lỗi của đường stream. Đường stream dùng `media.transcodings[].url` để lấy `{url}` trỏ tới CloudFront `playback.media-streaming.soundcloud.cloud` và trả 200. Ở lần chạy đầu của TASK 15, The Following bị chặn vì upstream tự gọi download gốc. Lỗi được sửa bằng cách tách hẳn hai đường: stream đặt `downloadable=False` trước khi chuyển cho upstream.
