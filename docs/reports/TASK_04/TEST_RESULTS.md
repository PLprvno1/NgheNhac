# Kết quả kiểm thử TASK 04

Pixel_4 Emulator, API 37, ngày 27/11/2026. Ca queue chạy với ba tệp WAV tổng hợp 6 giây trong MediaStore. Smoke UI dùng MP3/WAV đã nhập từ TASK 01 và hai tone tổng hợp 24 giây của TASK 04. FLAC và M4A/AAC được tạo bằng FFmpeg ngoài project. Nguồn YouTube là dữ liệu thật từ Trang chủ.

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| Build debug và test APK | PASS | `assembleDebug`, `assembleDebugAndroidTest`. APK debug cài thành công qua ADB. |
| Unit test, instrumentation, lint | PASS | 3 unit test, 2 instrumentation test. Lint 0 lỗi và 12 cảnh báo. |
| Queue chọn bài, thêm cuối và chèn tiếp | PASS | EOS và chỉnh queue được kiểm thử qua MediaController. Chọn B trong danh sách A/B/C, giữ vị trí khi thêm, chèn tiếp đúng cả khi bật Shuffle. |
| Đổi thứ tự, trùng mục và xóa | PASS | Instrumentation dùng hai ID cùng nội dung để kiểm tra xóa đúng mục. ADB kéo tay nắm trong Queue Editor và dùng menu di chuyển. Bài và vị trí giữ nguyên lúc kéo. Clear Upcoming chỉ xóa các mục sau bài hiện tại. |
| Shuffle và Repeat | PASS | Bật Shuffle, Next theo hoán vị, tắt trả về thứ tự gốc. Repeat Off kết thúc, Repeat All quay đầu, Repeat One lặp. Next/Previous thủ công thoát mục lặp khi có mục kề. |
| Snapshot, Force Stop và URI không khả dụng | PASS | So ID bài, thứ tự trộn, vị trí và chế độ sau Force Stop. Khôi phục Pause. Đổi tên tạm một AAC fixture, kiểm tra bỏ qua mục và khôi phục tên. |
| Service, Mini Player, thông báo và nền | PASS | Giữ bài khi đổi tab/Activity/theme, về Home Android và tắt màn hình. MediaSession nhận Pause từ điều khiển hệ thống, Mini Player đồng bộ, thông báo gắn với app. |
| MP3, WAV, FLAC và M4A/AAC | PASS | Các fixture được phát. Với FLAC và AAC, nhập SAF, xác nhận nghệ sĩ và thời lượng 24 giây, phát, pause, seek và thấy mục trong hàng đợi. |
| YouTube IFrame foreground | PASS | Mở từ Home, phát 2 video, Previous quay lại đầu phiên. Android Home tháo IFrame, quay lại ở trạng thái sẵn sàng. Native giữ queue và vị trí. Lệnh Play native qua hệ thống bị chặn trong lúc IFrame chạy. |
| Queue rỗng, một mục | PASS | Mở Queue Editor trống từ Options Menu. “Phát tiếp theo” tạo một mục ở trạng thái Pause. |
| ContextMenu và cỡ chữ lớn | PASS | Menu đồng nhất ở Library, Favorites, Local Search và Nghe gần đây trên Home. Full Player vẫn mở được queue ở 320dp với font scale 1.3. |
| Tự chuyển khi video YouTube kết thúc | NOT_TESTED | Smoke xác nhận chuyển bằng nút. Thao tác tua thử chưa tạo sự kiện kết thúc trong thời gian quan sát. |
| Từng entry point online và thiết bị thật | NOT_TESTED | Home là lối vào live. Search, Channel và Playlist được kiểm tra tích hợp qua mã nguồn. Tai nghe và gián đoạn Audio Focus chưa đo trên thiết bị thật. |

Các cảnh báo lint gồm cập nhật dependency, JavaScript của IFrame, bố cục cũ và nhận xét lint về lớp xử lý touch của tay nắm. Đổi thứ tự bằng menu cũng đã chạy qua trên emulator.

## Lượt gọi

ADB ghi 2 lượt `videos.list` cho mục nổi bật trên Home, cả hai trả HTTP 200. Có 0 lượt `search.list`. Lệnh Next/Previous chạy trong IFrame với danh sách đã có. Theo tài liệu YouTube, hai lượt tương ứng hai đơn vị quota dùng chung. Chi phí phát sinh 0 đồng. [Log ADB đã lọc](playback-smoke.log) · [Chi phí quota](https://developers.google.com/youtube/data/determine_quota_cost)

## Ảnh chụp

- [Full Player, Shuffle và Repeat](screenshots/01-full-player.png) · [Queue Editor](screenshots/02-queue-dark.png) · [Hàng đợi sau khi thêm](screenshots/03-queue-after-add.png) · [ContextMenu](screenshots/04-context-menu.png)
- [Mini Player đang phát](screenshots/05-mini-playing.png) · [Queue sáng](screenshots/06-queue-light.png) · [YouTube foreground](screenshots/07-youtube-session.png) · [Khôi phục Pause](screenshots/08-restored-paused.png)
