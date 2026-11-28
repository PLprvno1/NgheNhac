# YouTube Data API trong TASK 03

## Endpoint và quota

| Endpoint | Luồng | Tham số chính | Đơn vị theo tài liệu hiện hành |
|---|---|---|---|
| `videos.list` | Video nhạc nổi bật trên Home | `chart=mostPopular`, `regionCode=VN`, `videoCategoryId=10`, `maxResults=8`, `part=snippet,contentDetails,status` | 1 trong quota dùng chung |
| `search.list` | Kết quả video, kênh hoặc playlist; dự phòng video kênh | `type`, `order`, `maxResults=10`, `pageToken`, `q` khi tìm theo từ khóa, `channelId` khi tìm video kênh. Video nhạc theo từ khóa dùng Music, VN, `videoEmbeddable`, `videoSyndicated` và `videoDuration`. | 1 trong bucket Search Queries riêng |
| `videos.list` | Bổ sung thời lượng và điều kiện nhúng | Batch ID của mỗi trang, `part=contentDetails,status` | 1 trong quota dùng chung |
| `channels.list` | Metadata kênh và ID uploads | `id`, `part=snippet,contentDetails` | 1 trong quota dùng chung |
| `playlists.list` | Metadata của một playlist đã chọn, có số video khi API trả | `id`, `part=snippet,contentDetails` | 1 trong quota dùng chung |
| `playlistItems.list` | Video playlist công khai hoặc uploads từ kênh | `playlistId`, `maxResults=12`, `pageToken`, `part=snippet,contentDetails` | 1 trong quota dùng chung |

Mặc định theo tài liệu Google hiện tại, Search Queries có 100 lượt/ngày riêng. Các endpoint dùng chung nêu trên thuộc nhóm 10.000 đơn vị/ngày mặc định. App ghi số lượt gửi quan sát được, kể cả lượt kết nối bị gián đoạn. Quota còn lại của project cần số liệu từ Google Cloud. [Quota Calculator](https://developers.google.com/youtube/data/determine_quota_cost)

## Kiểm chứng Music ở Việt Nam

YouTube ghi nhận thay đổi nguồn của `mostPopular` từ 21/07/2025 sang Trending Music, Movies và Gaming. Tài liệu `videos.list` cho phép kết hợp chart với khu vực và danh mục. Smoke test trên emulator trả HTTP 200 và 8 mục có category ID 10 với tham số Việt Nam. Khu vực chọn dữ liệu cho người xem ở Việt Nam, còn quốc tịch nghệ sĩ hay ngôn ngữ video phụ thuộc nội dung YouTube trả về. UI gọi mục này là “Video nhạc nổi bật”. Khi rỗng hoặc chart không được hỗ trợ, người dùng vẫn có thể chọn chủ đề để tìm. [Revision History](https://developers.google.com/youtube/data/revision_history#july-10-2025) · [Videos list](https://developers.google.com/youtube/data/reference/rest/v3/videos/list)

## Tiết kiệm lượt gọi và xử lý lỗi

- Một trang nổi bật mỗi phiên màn hình Home sau khi đã đồng ý. Các chip chủ đề, tìm kiếm, mở chi tiết và phân trang đều theo thao tác người dùng. Kênh ưu tiên uploads playlist. Nếu uploads ID bị thiếu hoặc API báo danh sách không công khai, app mới tìm theo `channelId`. Với khóa public, tìm kiếm theo channel ID có giới hạn tối đa 500 video. [Channels resource](https://developers.google.com/youtube/data/reference/rest/v3/channels) · [Search list](https://developers.google.com/youtube/data/reference/rest/v3/search/list)
- Cache response thành công trong bộ nhớ tối đa 40 mục với TTL 15 phút khi truy xuất. Các luồng đồng thời gộp theo URI đầy đủ. Một query lặp trong phiên có thể đọc lại cache. App xóa cache phiên khi rút quyền YouTube và không lưu JSON, thumbnail hay lịch sử video YouTube vào Room hoặc file cache riêng. [YouTube Developer Policies](https://developers.google.com/youtube/terms/developer-policies)
- Thứ tự Liên quan, Mới nhất, Lượt xem và các khoảng thời lượng theo API. Chữ “Official” trong tiêu đề do nguồn cung cấp. App dùng nhãn Kênh hoặc Playlist YouTube theo kiểu kết quả. Thông tin khu vực và khả năng nhúng làm chỉ dẫn cho người dùng. IFrame còn có thể từ chối phát theo phiên. [Search list](https://developers.google.com/youtube/data/reference/rest/v3/search/list) · [IFrame API](https://developers.google.com/youtube/iframe_api_reference)
- Khi offline, app báo mất mạng trước khi gửi request. Retry lỗi kết nối hoặc HTTP tạm thời là thao tác đơn, không có lịch lặp tự động. Quota và giới hạn tần suất có thông báo riêng. Lỗi playlist bị xóa hoặc không public nhường chỗ cho thông báo và đường mở YouTube. [Playlist items list](https://developers.google.com/youtube/data/reference/rest/v3/playlistItems/list) · [Playlists list](https://developers.google.com/youtube/data/reference/rest/v3/playlists/list)

## Lượt gọi quan sát được

| Endpoint | Lượt gửi |
|---|---:|
| `search.list` | 9 |
| `videos.list` | 12 |
| `channels.list` | 2 |
| `playlists.list` | 2 |
| `playlistItems.list` | 5 |

ADB ghi nhận **9 lượt Search Queries và 21 lượt thuộc nhóm dùng chung** trong quá trình triển khai và smoke test. Bảng tính theo số lượt gửi từ app. Hai phản hồi 404 ở uploads kênh và lần khởi chạy bị gián đoạn vẫn nằm trong số lượt quan sát. Các lượt thử offline không gửi Data API. [Log smoke đã lọc](api-smoke.log)
