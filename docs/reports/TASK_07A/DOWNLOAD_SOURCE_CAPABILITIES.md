# Quyền tải theo từng nguồn

| Nguồn đang phát | Trạng thái | Nhận diện và điều kiện |
|---|---|---|
| YouTube IFrame | BLOCKED cho tải trực tiếp | Hàng hành động lấy `videoId` của mục hiện tại trong phiên. Resolver cần ánh xạ đã xác minh tới MP3 độc lập cùng bản ghi. YouTube API Developer Policies quy định giới hạn lưu nội dung để phát offline. [Chính sách YouTube](https://developers.google.com/youtube/terms/developer-policies), [IFrame API](https://developers.google.com/youtube/iframe_api_reference) |
| SoundCloud Widget | BLOCKED cho tải trực tiếp | Dùng permalink của track và index Widget khi state đã xác minh, kể cả track preview. Đổi index xóa capability trước. Điều khoản API giới hạn lưu để nghe offline kể cả khi tác giả bật nút tải trên SoundCloud web. [SoundCloud API Terms](https://developers.soundcloud.com/docs/api/terms-of-use), [Widget API](https://developers.soundcloud.com/docs/api/html5-widget), [Tải trên trang SoundCloud](https://help.soundcloud.com/hc/en-us/articles/115003448787-Downloading-tracks) |
| Bach BWV 846, Musopen qua Wikimedia | PASS cho tệp độc lập | MP3 transcode chính thức từ bản ghi CC0. Khởi tạo download riêng từ Tải xuống. [Nguồn và giấy phép CC0](https://commons.wikimedia.org/wiki/File:JS_Bach_-_Well_Tempered_Clavier_-_Prelude_in_Fugue_No.1_in_C_major.ogg) |
| URL HTTPS độc lập do người dùng cung cấp | AVAILABLE sau khi địa chỉ hợp lệ | Xác nhận quyền lưu và tiến hành kiểm tra response/codec. Tệp do người dùng nhập có thể thử lại trong cùng phiên hoặc nhập cùng URL sau khi khởi động lại. |

Bundled catalog gắn key nền tảng với địa chỉ tệp đã duyệt từ chủ sở hữu. Bản ghi CC0 có key riêng. CHECKING, AVAILABLE, AUTHORIZATION_REQUIRED và ALREADY_DOWNLOADED điều khiển UI; URL nguồn phát nhúng không được dùng để tạo tác vụ. Kết quả kiểm tra theo key và generation để trạng thái của bài trước không xuất hiện ở bài vừa chuyển.

