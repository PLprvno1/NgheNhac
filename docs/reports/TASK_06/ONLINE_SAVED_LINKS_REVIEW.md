# Bookmark trực tuyến

**PASS trong phạm vi bookmark đã triển khai.** App lưu định danh công khai được người dùng chủ động chọn, thời điểm và nhãn người dùng tự nhập. Bookmark tách khỏi Favorites cục bộ và Playlist Media3. Lưu hoặc bỏ lưu không gọi Like/Follow hay chỉnh tài khoản.

- **SoundCloud.** Lưu permalink canonical bài hoặc playlist. Mở bookmark debug dùng oEmbed và Widget chính thức, bản phân phối giữ mở liên kết chính thức. Đường mở thẳng permalink không tìm qua Tavily lần nữa. Phạm vi ứng dụng đa nguồn vẫn phải tôn trọng giới hạn trong mục Content and Privacy. Bookmark không mở rộng quyền nhúng hoặc tạo trải nghiệm phát tự động xuyên nguồn. [Điều khoản SoundCloud](https://developers.soundcloud.com/docs/api/terms-of-use) · [oEmbed](https://developers.soundcloud.com/docs/oembed) · [Widget API](https://developers.soundcloud.com/docs/api/html5-widget)
- **YouTube.** Giữ video ID, nhãn tùy chọn và thời điểm, không giữ title, channel, artwork hay stream. Bookmark hết hạn sau 30 ngày, được lọc khi hiển thị và dọn khi mở app hoặc Thư viện. Mở lại bằng IFrame kiểm tra availability hiện tại. Cơ chế áp dụng thời hạn cho ID từ Data API nhằm đáp ứng phạm vi dữ liệu không được ủy quyền trong III.E.4. [YouTube Developer Policies](https://developers.google.com/youtube/terms/developer-policies) · [IFrame Player API](https://developers.google.com/youtube/iframe_api_reference)

Dữ liệu lịch sử nghe chi tiết có phạm vi local Media3. Không lưu history riêng từ player nhúng. Các lượt kiểm thử thực tế được ghi trong TEST_RESULTS.
