# TASK 07A · Tải MP3 và nghe offline

**Môi trường** · NgheNhac debug · Pixel_4 API 37 x86_64 · Java/XML · Media3 1.11.1 · Room 3 · 0 đồng.

| Phần việc | Kết quả |
|---|---|
| Windows tool | PARTIAL · Port nghiệp vụ kiểm tra nguồn, tiến độ, hủy, thử lại và công bố tệp sang Java. |
| Android downloader | PASS · Tải trực tiếp MP3 BWV 846 CC0 từ Wikimedia qua HTTPS. Cùng 4.028.703 byte và SHA-256 với tệp nguồn. |
| Chuyển MP3 từ định dạng khác | PARTIAL · Tải MP3 có sẵn hoạt động. Chưa tích hợp encoder Android. |
| Tải trực tiếp YouTube/SoundCloud | BLOCKED · Hàng hành động có kiểm tra đúng mục đang phát. Hai nguồn nhúng chưa có mapping tệp được phép cho các mục thử. |
| MediaStore, SAF, và ba bộ lọc offline | PASS · Music/NgheNhac/, quyền bị từ chối, FLAC trong Download, nhập SAF, loại trùng và cập nhật khi xóa tệp. |
| Phát offline, nền và tắt màn hình | PASS · MediaSession đo được vị trí tiếp tục tăng ở Home, Cài đặt và tắt màn hình. |
| Room và Audio Tools | PASS · Giữ dữ liệu cũ, dùng cùng ExoPlayer và Audio Tools, Listening Events mới theo TrackKey cục bộ. |

Vào **Thư viện → Tải xuống → Bản MP3 CC0 từ Wikimedia** để lưu thử. Phát lại từ **Nhạc đã tải → Tải từ NgheNhac**. Bản tải đã kiểm tra có thể mở bằng Android qua content URI. Hai công việc tải có thể chạy đồng thời; luồng tải và phát không cần PC.

Xem [kết quả kiểm thử](TEST_RESULTS.md), [mô tả phát nền](BACKGROUND_PLAYBACK_TEST.md), ảnh thực và log tóm tắt đi kèm.

