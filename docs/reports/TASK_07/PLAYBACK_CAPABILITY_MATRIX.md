# Phạm vi theo nguồn phát

| Nguồn | Equalizer | Visualizer | Sleep Timer | Music Statistics |
|---|---|---|---|---|
| Nhạc thiết bị (Media3) | AudioFX theo session | Android Visualizer hoặc PCM của cùng ExoPlayer | Phút hoặc hết bài | Listening Events Room 2 |
| SoundCloud Widget | NOT_SUPPORTED | NOT_SUPPORTED | NOT_SUPPORTED | NOT_SUPPORTED |
| YouTube IFrame | NOT_SUPPORTED | NOT_SUPPORTED | NOT_SUPPORTED | NOT_SUPPORTED |
| Fixture streaming debug cũ | NOT_SUPPORTED | NOT_SUPPORTED | NOT_SUPPORTED | NOT_SUPPORTED |

Audio Tools được mở từ Full Player dành cho mục có TrackKey cục bộ. NativePlayback thông báo khi nguồn nhúng giành quyền phát. Sự kiện đó tháo AudioFX và capture, đồng thời hủy hẹn giờ cục bộ.
