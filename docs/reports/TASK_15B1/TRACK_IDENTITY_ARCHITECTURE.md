# Định danh và metadata

| Đối tượng | Định danh phát | Liên kết nguồn |
|---|---|---|
| SoundCloud online | `SOUNDCLOUD:https://soundcloud.com/uploader/slug` | ID số từ resolver là thuộc tính đối chiếu |
| File tải từ SoundCloud | `LOCAL:content://…` | `originKey` từ `DownloadTask.sourceKey` đã xác minh |
| File cục bộ độc lập | `LOCAL:content://…` | Không có `originKey` |
| YouTube | Namespace `YOUTUBE` | Theo luồng YouTube hiện có |

`SoundCloudIdentity` chuẩn hóa host, chữ hoa/thường, dấu gạch chéo cuối và tham số tracking hợp lệ. URL stream ký, token riêng tư, link bộ sưu tập và host CDN bị loại khỏi đường tạo identity. Hai permalink khác nhau được giữ riêng dù title và artist trùng nhau. Local-first tìm theo khóa catalog đã xác minh, rồi khóa file gốc của uploader.

`MediaItem.mediaId` nhận diện vị trí queue. `QueueMedia.identity` nhận diện bản thu hoặc file theo nguồn. `QueueMedia.trackKey` phục vụ thao tác thư viện LOCAL hiện tại. `QueueMedia.downloadOrigin` đọc liên kết riêng của file tải khi màn hình chỉ có `MediaItem`.

Khi mở từ Search, title, artist và ảnh đã hiển thị được đưa lên cùng `MediaItem`. Resolver điền phần còn thiếu. Mỗi trường chữ có cờ fallback riêng. Cờ chỉ mất khi trường tương ứng được giải quyết. Resolver gửi ID khác với ID đã biết sẽ bị bỏ qua. Cùng `MediaItem` được dùng cho Mini Player, Full Player, Queue và MediaSession của ExoPlayer hiện có.

Snapshot phiên bản 1 thêm trường tùy chọn `fallbackFields` và `downloadOrigin`. Snapshot cũ được dự phòng bằng kiểm tra slug khi đã đánh dấu fallback. Signed stream URL thuộc đường phát tạm thời. Room vẫn dùng schema v3.
