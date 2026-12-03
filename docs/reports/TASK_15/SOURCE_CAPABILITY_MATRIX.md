# Ma trận khả năng theo nguồn – TASK 15

| Nguồn / trạng thái | Engine | Phát nền, tắt màn hình | Notification / lockscreen | Queue, Shuffle, Repeat | Seek | Sleep Timer, EQ | Lưu phiên |
|---|---|---|---|---|---|---|---|
| Local / đã tải (`content://`) | ExoPlayer native | Có | Có | Có | Có | Có | Có |
| SoundCloud public, `policy=ALLOW/MONETIZE`, Demo | ExoPlayer native, AAC HLS 160 kbps | **Có (TASK 15)** | Có | Có | Có | Có | Có, lưu permalink và resolve lại khi phát |
| SoundCloud `policy=SNIP` (chỉ nghe thử 30 s) | Không phát native | – | – | Bị bỏ qua trong queue | – | – | – |
| SoundCloud `policy=BLOCK` | Không phát | – | – | Bị bỏ qua | – | – | – |
| SoundCloud private / secret link / playlist (set) | Widget foreground (như cũ) | Không | Không | Không | Theo Widget | Không | Không |
| SoundCloud trên Standard hoặc khi `-PsoundcloudNativeStream=false` | Widget foreground (như cũ) | Không | Không | Không | Theo Widget | Không | Không |
| YouTube | IFrame foreground (không đổi) | Không | Không | Theo IFrame | Có | Không | Không |

Thứ tự Hybrid: (1) file đã tải hợp lệ, (2) native SoundCloud stream, (3) Widget foreground, chỉ dùng khi build không hỗ trợ native, khi link là playlist, hoặc khi người dùng chủ động chọn sau thông báo từ chối, (4) thông báo lỗi kèm lý do.

Lý do được hiển thị bằng tiếng Việt: nghe thử 30 s, bị chặn theo khu vực, không có luồng, mất mạng hoặc phản hồi chậm, SoundCloud giới hạn yêu cầu, SoundCloud từ chối cấp luồng.
