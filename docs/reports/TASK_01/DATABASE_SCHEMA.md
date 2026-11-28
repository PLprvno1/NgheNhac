# Schema Room

Database `nghenhac.db`, **version 1**, export bật tại [app/schemas](../../../app/schemas/com.example.nghenhac.data.database.MusicDatabase/1.json). Khi đổi cấu trúc, tăng version, thêm migration cụ thể và xác minh trên schema đã export.

| Bảng | Primary key | Trường và ràng buộc | Dùng trong TASK 01 |
|---|---|---|---|
| `local_tracks` | `trackKey` | URI, title, artist, album, artwork nullable, durationMs nullable, imported. TrackKey gồm prefix LOCAL và URI đã chuẩn hóa. | Import SAF, tham chiếu cho favorite và gần đây. |
| `favorites` | `trackKey` | FK đến local_tracks, cascade khi xóa bản ghi track, addedAt. Primary key đồng thời index khóa ngoại. | Observe danh sách, thêm và xóa bằng transaction. |
| `listening_history` | `trackKey` | FK đến local_tracks, cascade theo bản ghi, playedAt có index. | Chỉ ghi khi Media3 bắt đầu phát thực tế. Trang chủ đọc tối đa 10 bài gần đây. |
| `playlists` | `id` tăng tự động | name, createdAt. | Danh sách đọc thực tế, CRUD dành cho task sau. |
| `playlist_tracks` | `playlistId, position` | FK cascade đến playlists và local_tracks, index trackKey. Primary key hỗ trợ một bài ở nhiều vị trí và thứ tự phát. | Chuẩn bị schema. |

`LibraryDao` dùng transaction khi thêm/bỏ favorite và ghi lượt nghe. `ensureTrack` dùng INSERT IGNORE để giữ cờ imported, import có upsert metadata. Cascade áp dụng cho bản ghi SQLite. Thao tác favorite và playlist xử lý quan hệ dữ liệu, quyền đọc SAF vẫn giữ cho tệp đã nhập. Library Worker chạy truy vấn ghi/đọc ngoài main thread, Room phát LiveData cho UI.

YouTube metadata chỉ tồn tại trong bộ nhớ của màn hình tìm kiếm. Room chỉ dành cho nhạc cục bộ trong TASK 01. Nếu bổ sung persistence YouTube sau này, xác định từng trường dữ liệu và vòng đời đồng ý, làm mới/xóa theo chính sách trước khi triển khai. [Room](https://developer.android.com/jetpack/androidx/releases/room) · [YouTube Developer Policies](https://developers.google.com/youtube/terms/developer-policies)
