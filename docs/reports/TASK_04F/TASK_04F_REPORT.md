# TASK 04F · SoundCloud audio streaming

PoC debug của NgheNhac phát nhạc thật trên Android Emulator Pixel_4 API 37 bằng SoundCloud Widget chính thức. Bài Việt Nam và quốc tế đều có READY, PLAY và vị trí tăng. Android ghi nhận luồng audio media ở trạng thái started 48 kHz khi **Happier** phát. Kết quả dùng URL công khai, không cần tài khoản SoundCloud và chi phí 0 đồng.

## Kết quả theo mức

| Mức | Trạng thái | Minh chứng |
| --- | --- | --- |
| 1 · oEmbed | PASS | HTTP 200 cho bài, playlist và hồ sơ nghệ sĩ. Có tiêu đề, uploader, artwork và iframe |
| 2 · Widget | PASS | READY trên Pixel_4 |
| 3 · Audio thật | PASS | PLAY, tiến độ tăng và Android AAudio bắt đầu |
| 4 · Full hoặc preview | PASS | Nhiều bài có FINISH ở đúng mốc công bố. Một bản live phát khoảng 30 giây |
| 5 · Điều khiển | PASS | Play/Pause, tua giữa bài, tiếp tục phát và tua gần cuối |
| 6 · Playlist | PASS | Play từ đầu, Next, Previous, chọn index và tự chuyển sau FINISH |
| 7 · Navigation và điều phối | PASS | Lối vào debug, giữ track local và chuyển giữa SoundCloud, Media3 và YouTube |
| 8 · Background/Mini Player | NOT_TESTED | Phạm vi foreground. Lifecycle hủy Widget khi rời màn |

## Trả lời các câu hỏi của task

1. **Có phát nhạc trên Emulator.** Với bài của Đen, vị trí phát từ 0 lên 3.450 ms trước khi tạm dừng. Bài quốc tế **Happier** cũng tiến đến đoạn cuối và Android xác nhận có audio đang phát.
2. **Có thể nghe trọn bài tùy nội dung.** Phép thử tua gần cuối và chờ FINISH xác nhận các bài được phân loại Full track. Bản **Không Thể Say (Live at GENfest 24)** kết thúc tại 29.753 ms dù bản đăng dài 327.027 ms.
3. **Tìm kiếm qua SoundCloud Search.** Mở giao diện chính thức bằng Intent, tìm theo tên/ca sĩ, sao chép URL bài hoặc playlist rồi dán vào PoC. Danh sách tuyển chọn là lối vào thứ hai. Tìm kiếm REST trong app cần quyền API hợp lệ. [SoundCloud Search](https://help.soundcloud.com/hc/en-us/articles/115003568168-Search-on-SoundCloud)
4. **Artist Pro chỉ liên quan đăng ký API REST mới.** Widget và oEmbed công khai đã chạy mà không cần thuê bao. [Đăng ký API](https://developers.soundcloud.com/docs/api/register-app)
5. **Widget có phát/tạm dừng, tua và điều khiển playlist.** Màn Android cung cấp các nút đã dùng qua Widget API. Tài liệu phương thức và kết quả runtime nằm trong [TEST_RESULTS.md](TEST_RESULTS.md). [Widget API](https://developers.soundcloud.com/docs/api/html5-widget)
6. **Playlist có state riêng.** Bài đầu phát từ index 0. Next sang 1, Previous về 0, chọn bài số 3 sang index 2. Sau FINISH của bài đó, Widget tự phát index 3.
7. **PoC chạy foreground.** Rời màn SoundCloud khiến WebView bị hủy. Chức năng tiếp tục phát khi chạy nền nằm ngoài luồng đã triển khai.
8. **Mini Player hiện có gắn với Media3.** PoC SoundCloud dùng WebView và Widget API. Tái sử dụng Mini Player native cần luồng chính thức tương thích Media3 cùng quyền phát phù hợp.
9. **Media3 và YouTube tiếp tục dùng player hiện có.** NgheNhac phối hợp quyền phát của player nhúng để ngăn phát chồng và giữ snapshot native.
10. **Nên duyệt thử tích hợp chính thức ở TASK 04G nếu foreground và nhập link đáp ứng demo.** Kết quả hỗ trợ lựa chọn Widget, đường tìm SoundCloud và danh sách mẫu. Các quyết định về REST, Mini Player và phát nền phụ thuộc quyền API, điều kiện nội dung và phạm vi người dùng cần.

Chi tiết [kho nhạc](MUSIC_CATALOG_TEST.md), [kiến trúc](WIDGET_ARCHITECTURE.md), [khả năng](PLAYBACK_CAPABILITIES.md), [API](SOUNDCLOUD_API_REVIEW.md), [kiểm thử](TEST_RESULTS.md) và [giới hạn](KNOWN_LIMITATIONS.md).
