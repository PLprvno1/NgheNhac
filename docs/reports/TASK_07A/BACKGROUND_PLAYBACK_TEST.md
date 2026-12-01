# Phát offline và phát nền trên Pixel_4

App debug, Android API 37, x86_64. File Bach BWV 846 đã lưu qua MediaStore. Tắt Wi-Fi và dữ liệu, xác nhận `Active default network: none`. Dùng các mốc vị trí tại thời điểm MediaSession pause để so sánh vị trí thực, cùng `dumpsys audio` kiểm tra luồng USAGE_MEDIA.

| Bước | Vị trí chốt (ms) | Chênh lệch (ms) |
|---|---:|---:|
| Full Player offline trước khi rời | 1091 | — |
| Sau Android Home | 6721 | 5630 |
| Sau khi chuyển sang Cài đặt Android | 12062 | 5341 |
| Sau khoảng tắt màn hình | 19397 | 7335 |

Trong khoảng tắt màn hình, `mWakefulness=Asleep`, MediaSession PLAYING và audio track vẫn started. Chốt pause ngay khi bật màn hình lại để lấy anchor. Kéo bảng thông báo trên Android Home rồi chạm Pause của thẻ NgheNhac. MediaSession trả PAUSED tại 42384 ms. Next/Previous qua MediaSession đổi track rồi quay lại đúng BWV 846.

AudioPlaybackService vẫn khai báo `mediaPlayback` và dùng hành vi onTaskRemoved mặc định của MediaSessionService. Sau khi vuốt thẻ NgheNhac khỏi Recents, danh sách task không còn app nhưng MediaSession và Android AudioTrack vẫn phát. Force Stop kết thúc session. Mở lại app khôi phục BWV 846 ở trạng thái pause tại 56751 ms. Những phép thử giấc ngủ dài và tùy biến OEM nằm ngoài lab. [Media3 background playback](https://developer.android.com/media/media3/session/background-playback)

