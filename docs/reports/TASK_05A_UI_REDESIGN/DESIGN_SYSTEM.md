# Design system NgheNhac

Dark là thiết lập mặc định khi chưa có tùy chọn giao diện. Tùy chọn Sáng, Tối và Theo hệ thống vẫn dùng cơ chế cài đặt hiện có.

| Token tối | Màu | Vai trò |
| --- | --- | --- |
| Nền | `#0B0D0C` | Canvas, app bar và thanh tab |
| Bề mặt | `#151816` | Nền ô nhập và vật liệu cấp một |
| Bề mặt nổi | `#202521` | Kết quả, mini player, nút phụ và trạng thái trống |
| Accent | `#4AE68A` | Play, trạng thái đã chọn và tiến độ |
| Chữ chính | `#F2F7F2` | Tên bài, header và hành động |
| Chữ phụ | `#A7B4AB` | Nghệ sĩ, nguồn, thời lượng và status |
| Chữ trên accent | `#071610` | Nội dung nút xanh |

Material 3 DayNight với typography display 32sp, section 22sp, track 16sp và metadata 12–14sp. Góc nhỏ 10dp, panel 16dp, khung player 24dp. Spacing dùng đơn vị 4/8dp. Playback icon quan trọng có mô tả hành động và đích chạm ít nhất 48dp. Artwork đệm dùng dấu sóng của NgheNhac. Logo của nhà cung cấp được giữ riêng theo nhận diện gốc.

Biến thể sáng sử dụng cùng cấu trúc màn hình, với màu diệp lục sẫm trên nền dịu. Motion dùng ripple, chuyển artwork và nhấn play ngắn khi cài đặt animation cho phép.
