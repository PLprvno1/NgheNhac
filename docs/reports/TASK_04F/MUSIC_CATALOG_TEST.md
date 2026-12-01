# Kho nhạc kiểm chứng

Smoke test 28/11/2026 trên Pixel_4 API 37. Cột **Công bố** dùng thời lượng của bản đăng do Widget trả qua `getCurrentSound`. Cột **Mốc phát** dùng vị trí tại FINISH. Với bài trọn, mẫu thử đã phát đầu bài, tua đến gần cuối rồi chờ FINISH. Kết quả xác nhận đầu và cuối của bản đăng trong phiên thử.

| Nhóm | Bài / uploader | Công bố | Mốc phát | READY / PLAY và tiến độ | Phân loại |
| --- | --- | ---: | ---: | --- | --- |
| Việt Nam, rap | [Cô Gái Bàn Bên (Official) · denvau](https://soundcloud.com/den1305/den-co-gai-ban-ben-ft-lynk-lee) | 3:20.690 | 3:20.609 | Có / Có | Full track |
| Việt Nam, live | [Không Thể Say (Live at GENfest 24) · HIEUTHUHAI](https://soundcloud.com/hieuthuhai-sc/kh-ng-th-say-live-at-genfest) | 5:27.027 | ~0:30 | Có / Có | Preview trong phiên thử |
| Việt Nam, indie | [Lạ Lùng (Original) · Vũ.](https://soundcloud.com/toilavu/lalung) | 4:21.692 | 4:21.662 | Có / Có | Full track |
| Quốc tế, EDM/pop | [Happier (ft. Bastille) · marshmello](https://soundcloud.com/marshmellomusic/happier-ft-bastille) | 3:34.380 | 3:34.326 | Có / Có | Full track |
| Quốc tế, indie | [I Walk With Ghosts (CC-BY) · Scott Buckley](https://soundcloud.com/scottbuckley/i-walk-with-ghosts-cc-by) | 8:04.180 | 8:04.164 | Có / Có | Full track |
| Quốc tế, indie | [Life In Silico (CC-BY) · Scott Buckley](https://soundcloud.com/scottbuckley/life-in-silico-cc-by) | 3:56.356 | 3:56.360 | Có / Có | Full track |
| Chill, piano | [Wistful Rain · Ghostrifter Official](https://soundcloud.com/ghostrifter-official/wistful-rain) | 2:00.033 | 2:00.046 | Có / Có | Full track |
| Lo-fi | [On My Way (Lofi Study Music) · Ghostrifter Official](https://soundcloud.com/ghostrifter-official/on-my-way) | 2:22.289 | 2:22.284 | Có / Có | Full track |
| EDM, remix | [Downhearted (Chimeric Remix) · Monstercat](https://soundcloud.com/monstercat/downhearted-chimeric-remix) | 3:15.779 | 3:15.680 | Có / Có | Full track |
| Playlist | [Free Music · Project Life](https://soundcloud.com/project-life-88100663/sets/free-music) | 6 mục ở thời điểm thử | Bài đầu 8:04.180, vị trí đầu tăng | Có / Có | Playlist, xem kiểm thử chuyển bài |

Với HIEUTHUHAI, `getDuration` vẫn trả 327.027 ms. Khi để tự phát từ đầu, Widget nhận FINISH ở 29.753 ms. Kết quả trùng với lần tua thử và Widget có cờ preview.

oEmbed desktop trả HTTP 200 và thumbnail cho track, playlist và hồ sơ [Scott Buckley](https://soundcloud.com/scottbuckley). Widget Android lấy artwork từ iframe. URL có cú pháp hợp lệ nhưng không tồn tại trả 404 trên PC và hiển thị lỗi trên Emulator. Trường hợp chủ động tắt nhúng được xếp **NOT_TESTED** vì chưa có mẫu có thể xác minh độc lập.
