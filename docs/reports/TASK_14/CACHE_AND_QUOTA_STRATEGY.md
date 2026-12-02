# Cache và quota

| Nguồn | Khóa | Giới hạn và thời hạn |
|---|---|---|
| YouTube Data API | URI tham số của endpoint, loại, thứ tự, thời lượng, truy vấn, khu vực, page hoặc batch IDs. Key API ở header riêng. | 40 response trong bộ nhớ, mỗi mục tối đa 15 phút khi truy cập. Gộp request đang chạy. Làm mới bỏ qua cache các request thuộc lần truy vấn và cập nhật khi thành công. |
| SoundCloud qua Tavily | Truy vấn chuẩn hóa chữ thường. Offset đọc trong cùng tập đã tải. | 32 tập trong bộ nhớ, 10 phút mỗi tập, tối đa 20 mục theo API hiện có. Nếu tập hết hạn, tải thêm báo làm mới thay vì phát sinh truy vấn ngầm. |
| SoundCloud oEmbed | Permalink công khai đã chuẩn hóa | 96 mục metadata, thành công 5 phút, lỗi 45 giây. Tối đa hai lượt làm giàu mỗi page. |
| Thiết bị | Index duy nhất theo revision của thư viện | 15 giây, chỉ giữ index tối đa 20.000 bài. Bỏ qua cache khi làm mới, vô hiệu hóa khi nhập tệp/thư mục. |
| Artwork | URL ảnh được hỗ trợ, URI audio cục bộ, generation của cache | LRU 8 MiB, ảnh 60 giây, kết quả thiếu 5 giây. Gộp tác vụ trùng, tối đa 3 worker và 64 tác vụ chờ. |

YouTube kiểm tra key và consent trước khi dùng cache. Kết nối mạng được kiểm tra ở biên HTTP để cache nóng vẫn phục vụ offline. Lỗi mạng/timeout và 5xx đủ điều kiện hiện Retry. Quota và rate limit dùng thông báo riêng và chờ thao tác người dùng. Tavily giữ cơ chế kiểm tra gói miễn phí và hạn mức của baseline. Không làm mới theo timer.

Cache online nằm trong bộ nhớ tiến trình. SoundCloud lưu metadata mô tả và permalink công khai, còn URL Widget được lấy khi mở trình phát. Dữ liệu stream và credentials nằm ngoài các cache này. Telemetry debug chỉ ghi nguồn, endpoint, trạng thái cache, thời gian và số hàng.

[YouTube Developer Policies](https://developers.google.com/youtube/terms/developer-policies) · [YouTube Quota](https://developers.google.com/youtube/data/determine_quota_cost) · [SoundCloud API Terms](https://developers.soundcloud.com/docs/api/terms-of-use) · [SoundCloud oEmbed](https://developers.soundcloud.com/docs/oembed)
