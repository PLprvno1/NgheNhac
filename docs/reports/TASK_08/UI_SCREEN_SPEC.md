# Màn hình và ảnh thực tế

Java + XML/ViewBinding, không Compose. Tái dùng Material3 DayNight, Dynamic Color, hero_panel, TrackAdapter, NativeTrackMenu, PlaylistDialogs và toolbar/back. Dark mặc định vẫn từ Appearance của ứng dụng; không thay theme selector.

| Ảnh | Bằng chứng |
|---|---|
| 01-home-personalized.png | Home thật, 19 bài Daily Mix, bốn tile |
| 02-daily-mix.png | Playlist thông minh, lý do, artwork, Favorite |
| 03-smart-popular.png | Danh sách nghe nhiều từ dữ liệu thực |
| 04-saved-playlist.png | Snapshot thường TASK 08 - Daily Mix |
| 05-wrapped-overview.png | Kỳ, phạm vi ghi nhận, phút/lượt |
| 06-wrapped-top-tracks.png | Chỉ các bài đủ điều kiện |
| 07-wrapped-top-artists.png | Metadata artist thực, không tạo đủ năm |
| 08-share-preview.png | Preview PNG trước ACTION_SEND |
| 09-personalization-settings.png | Bật/tắt, refresh, reset, history |
| 10-home-offline.png | Home khi Wi-Fi/data tắt |

Ảnh là adb screencap trên Pixel_4 1080×2280, không mockup. Story và nội dung dài cuộn được. Nút chính có tối thiểu 48dp; tile khoảng 72dp; các icon hàng nhạc dùng accessibility của component sẵn có. Không bắt buộc đủ top5 khi chỉ hai bài qualified.

NOT_TESTED: rà soát toàn bộ màn mới ở font cực lớn, TalkBack, landscape và Light/System trên nhiều thiết bị. Không tuyên bố đã kiểm chứng các cấu hình này chỉ vì dùng DayNight.
