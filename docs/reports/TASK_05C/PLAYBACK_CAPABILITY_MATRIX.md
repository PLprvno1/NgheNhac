# Khả năng theo nguồn

| Điều khiển | Local Media3 | YouTube IFrame | SoundCloud Widget debug |
| --- | --- | --- | --- |
| Phát, tạm dừng | Player và notification | Trình phát nhúng | Widget và nút native |
| Tua | Seek nếu item cho phép, thêm ±10 giây | Điều khiển do IFrame vẽ khi khả dụng | Native seek khi xác nhận item thường có thời lượng, theo giới hạn preview |
| Tốc độ | 0.5x đến 2.0x | Điều khiển do YouTube cung cấp khi có, app không cung cấp menu tốc độ | App không có điều khiển tốc độ |
| Trước/sau và danh sách | Timeline, UUID, chỉnh sửa | Phiên tối đa 25 mục đã tải, chọn index | Danh sách từ Widget, chọn index gốc |
| Shuffle / Repeat của app | Media3 | NOT_SUPPORTED | NOT_SUPPORTED |
| Khôi phục | Snapshot, paused, 1.0x | Cue mục trong cùng Activity ở foreground | Vị trí và index theo lifecycle, seek có điều kiện sau khi người dùng bấm phát |
| Lyrics | LRC/TXT cục bộ | NOT_SUPPORTED | NOT_SUPPORTED |
| Mini Player, phát nền | MediaSessionService | NOT_SUPPORTED | NOT_SUPPORTED |

Native giữ một MediaSessionService và một ExoPlayer, dùng Audio Focus và Audio Becoming Noisy của Media3. Khi trình nhúng lấy quyền phát, Local tạm dừng. Trình nhúng rời màn sẽ nhả quyền và Local vẫn chờ thao tác của người dùng.
