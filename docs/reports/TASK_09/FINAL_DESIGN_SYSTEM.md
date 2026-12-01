# Hệ giao diện cuối
Dùng Material/AppCompat và hệ token đang có; giữ xanh lá, không logo Spotify.

| Token | Dark | Light |
|---|---|---|
| Canvas | #0B0D0C | #F3F7F3 |
| Panel | #151816 | #FFFFFF |
| Raised | #202521 | #E8F0EA |
| Primary | #4AE68A | #12653B |
| Ink | #F2F7F2 | #10231A |
| Muted | #A7B4AB | #526158 |

- Font hệ thống: Display32sp, Screen26sp, Section22sp; body/track/caption từ Material. Wrapped dùng tỷ lệ trên nền20sp, không khóa kích thước pixel.
- Padding màn16dp; nhịp4/8/12/16/24dp. Radius10/16/24dp tùy cấp; Quick Access12dp.
- Artwork danh sách62dp; Mini48dp; local Full Player giữ312dp và vùng cuộn. Placeholder là hình của NgheNhac khi không có artwork.
- Điều khiển chính có đích chạm48dp; icon phụ dùng màu semantic, nội dung phụ ds_muted; artwork trang trí không đọc lặp bằng accessibility.
- Dark/Light/System dùng resources/theme hiện có. Dynamic Color320ms của Player được giữ, vẫn bật/tắt được.
- Landscape cần bố cục riêng cho Main/Search; màn hẹp/font lớn ưu tiên chữ/nút không bị cắt.

Không có hình ảnh AI hoặc bộ icon/logo bên thứ ba mới. Không đổi màu chủ đạo hoặc thêm dependency giao diện.
