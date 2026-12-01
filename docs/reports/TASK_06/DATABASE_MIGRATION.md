# Room 1 → 2

Ứng dụng đăng ký `MusicDatabase.MIGRATION_1_2`. Schema 1 và 2 đều được export ở `app/schemas`. Migration bổ sung cột, tạo bảng và tạo chỉ mục trong cùng quá trình nâng cấp của Room.

| Bảng | Thay đổi |
| --- | --- |
| playlists | Thêm description, updatedAt và coverRevision. Các giá trị cũ chưa có dữ liệu giữ NULL |
| playlist_tracks | Giữ khóa (playlistId, position) và hai khóa ngoại cascade. Thêm entryId duy nhất và addedAt nullable. ID mục cũ được tạo từ playlistId và position gốc |
| playlist_covers | JPEG tối đa 256 KiB, khóa theo playlistId, cascade khi xóa playlist |
| listening_events | UUID sự kiện, TrackKey, UUID mục queue, ngày bắt đầu/checkpoint/kết thúc, thời gian nghe, duration và trạng thái |
| saved_links | Khóa (source, locator), nhãn, loại, thời điểm lưu và ngày hết hạn nếu áp dụng |

Bảng local_tracks, favorites và listening_history giữ bản ghi cũ. Migration giữ cả những mục playlist trùng TrackKey và position không liền nhau. Xóa playlist chỉ cascade tham chiếu và cover của playlist. Trình phát dùng bản sao Timeline trong phiên. Lyrics và Playback Snapshot vẫn ở kho cũ ngoài database.

Instrumentation tạo một database schema 1 độc lập có đủ năm bảng, hai playlist, Favorites, History và mục trùng. Room mở trực tiếp lên schema 2, giữ từng ID/position, thử reorder và xóa chính xác mục trùng, từ chối khóa ngoại sai, kiểm tra cascade. So sánh cho thấy history cũ giữ mốc nghe và bảng sự kiện mới khởi đầu rỗng.
