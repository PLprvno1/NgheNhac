# Playlist thông minh

| Mix | Điều kiện / thứ tự |
|---|---|
| Daily Mix | Điểm cá nhân + đa dạng + thứ tự trong ngày; tối đa 30 |
| Nghe nhiều nhất | Qualified plays 30 ngày giảm dần, thời gian làm tie-break, rồi TrackKey |
| Đã lâu chưa nghe | Có listenedMs trước đây, lần gần nhất ≥14 ngày; ưu tiên Favorite và log lượt cũ |
| Nhạc mới thêm | DATE_ADDED MediaStore hoặc completedAt download hợp lệ, mới trước; tối đa 30 |
| Yêu thích phát lại | Favorite thật; ưu tiên chưa nghe/lâu chưa nghe; tối đa 30 |

Danh sách được tính từ query, không tạo bảng smart_playlist hay tự ghi playlist_tracks. Không đưa bookmark YouTube/SoundCloud vào Media3.

PersonalizationActivity dùng scaffold XML/ViewBinding và TrackAdapter/NativeTrackMenu sẵn có: artwork, lý do, Favorite, menu bài, loại trừ/hoàn tác. Có số bài, empty state và CTA quét nhạc.

Play All và Shuffle dùng copy danh sách tại thời điểm nhấn, gọi NativePlayback.playCollection(). Làm mới hoặc Room invalidation chỉ đổi màn gợi ý, không sửa Timeline/Queue đang phát. Play một bài cũng dùng copy snapshot.

Lưu thành playlist mở PlaylistDialogs cho nhập tên rồi gọi PersonalLibrary/transaction hiện có. Bản sao là playlist thường, độc lập với lần tính sau; không tự tạo khi chỉ mở màn.

Đã lưu và kiểm tra bản sao TASK 08 - Daily Mix gồm 19 bài trên Emulator. Các bài cũ, Favorite, cover và playlist người dùng không bị xóa.
