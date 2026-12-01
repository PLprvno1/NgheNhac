# Tích hợp nút tải ở Player

Hàng **Lưu / Tải MP3 / Chia sẻ** giữ vị trí TASK 07A. YouTube tra exact video ID. SoundCloud tra permalink đã chuẩn hóa từ track/index do Widget xác nhận. Token generation chống kết quả cũ và khi đổi mục, sheet xác nhận của mục trước được đóng. Tệp đã hoàn thành chỉ hiển thị Đã tải khi Android mở được URI và kích thước khớp.

Nguồn hợp lệ hiện thông tin format, CC0 và attribution trong sheet. Chỉ khi người dùng bấm xác nhận, service mới nhận task. Tệp Ogg từ Wikimedia được encode trên Android. Tệp MP3 gốc từ Free Music Archive đi thẳng đến MediaStore. Có thể mở đúng player từ mục tương ứng ở **Tải xuống → Nhạc có quyền tải**.

Luồng tệp độc lập và nguồn trực tuyến tách rõ. Không dùng stream IFrame, Widget, YouTube Data API, oEmbed hoặc CDN của nền tảng để lưu file. [YouTube policies](https://developers.google.com/youtube/terms/developer-policies), [YouTube IFrame API](https://developers.google.com/youtube/iframe_api_reference), [SoundCloud API terms](https://developers.soundcloud.com/docs/api/terms-of-use), [SoundCloud Widget](https://developers.soundcloud.com/docs/api/html5-widget), [Tải trên website SoundCloud](https://help.soundcloud.com/hc/en-us/articles/115003448787-Downloading-tracks)

