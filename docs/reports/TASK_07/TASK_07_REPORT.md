# TASK 07 · Audio Effects, Visualizer, Sleep Timer và Listening Statistics

**Môi trường** · NgheNhac debug · Pixel_4, Android API 37 · Media3 1.11.1 · Room schema 2 · 0 đồng.

## Kết quả

| Hạng mục | Kết quả | Bằng chứng |
|---|---|---|
| Equalizer | PASS | AudioFX trên session cục bộ. Pixel_4 công bố 5 dải, −15 đến +15 dB. Preset EDM đọc lại đúng 5 giá trị. Slider chuyển sang Tùy chỉnh và cấu hình phục hồi sau Force Stop. |
| Visualizer | PASS | PCM của ExoPlayer cho đỉnh FFT 215 Hz và 1765 Hz với tone 220 Hz và 1760 Hz. Cả ba chế độ có ảnh chụp trực tiếp khi phát. |
| Android Visualizer trên Pixel_4 | BLOCKED | API mở được nhưng lần thử chỉ với AudioFX không tìm thấy đỉnh 220 Hz. Đường Media3 PCM dự phòng cung cấp dữ liệu thật. |
| Sleep Timer | PASS | Service pause theo thời gian thực ở 2x và tại ranh giới bài với Repeat One hoặc hàng đợi nhiều mục. |
| Listening Statistics | PASS | SQL Room v2 và UI dùng cùng Listening Events cục bộ. Kiểm thử riêng quy tắc tính và xóa lịch sử. |

## Cách mở

- Full Player → menu ba chấm → Equalizer, Visualizer hoặc Hẹn giờ tắt nhạc.
- Thư viện → Thống kê. Có thể mở từ menu Thư viện nếu đang ở bộ lọc khác.

Bốn tính năng dành cho nhạc thiết bị. Visualizer chỉ hỏi RECORD_AUDIO từ màn phân tích khi người dùng chọn cấp quyền. Toàn bộ thống kê được xử lý trên thiết bị. Service tiếp tục sử dụng một ExoPlayer, một MediaSession, ListeningTracker, Room và Playback Snapshot hiện có.

Xem [TEST_RESULTS.md](TEST_RESULTS.md), [KNOWN_LIMITATIONS.md](KNOWN_LIMITATIONS.md), ảnh trong `screenshots/` và log tóm tắt trong `logs/`.

