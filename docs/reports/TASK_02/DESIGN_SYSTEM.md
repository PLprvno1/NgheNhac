# Design System NgheNhac

## Màu và chế độ hiển thị

| Vai trò | Tối | Sáng |
|---|---|---|
| Nền | #0F1016 | #F8F6FC |
| Surface | #191B24 | #FFFFFF |
| Surface cao | #242633 | #EEE9F6 |
| Primary / onPrimary | #BD9EFF / #231243 | #6335BC / #FFFFFF |
| Primary container / chữ trên container | #37275A / #E9DCFF | #E9DFFE / #33205B |
| Chữ chính / chữ phụ | #F8FAFC / #B5B1BF | #191624 / #5F566D |
| Accent, lỗi, thành công | #F472B6, #FFB4AB, #72D994 | #AA1F50, #B3261E, #17773D |

Token ngữ nghĩa ở `values/colors.xml`, `values-night/colors.xml` và `values/themes.xml`. Dark dùng tím nhạt trên nền tối để tăng tương phản của nút, Light dùng tím đậm và bề mặt trắng. Ánh xạ thanh hệ thống theo cấu hình theme hiện hành. Settings lưu Theo hệ thống, Sáng hoặc Tối bằng SharedPreferences. AppCompat áp dụng lựa chọn ngay, ViewModel tiếp tục sở hữu Search và MediaSessionService sở hữu playback.

## Kiểu chữ, khoảng cách và shape

Dùng sans-serif hệ thống có dấu tiếng Việt. `values/styles.xml` định nghĩa Display (36sp), Screen (28sp), Section (22sp), Track (16sp), Body (14sp) và Caption (12sp) trên Material 3. Nút dùng typography Material 3. Tiêu đề hàng tối đa hai dòng, metadata cho phép ngắt hoặc rút gọn theo vai trò. Ưu tiên đọc nội dung bằng TalkBack thay vì chỉ dựa vào màu.

`values/dimens.xml` dùng các bước 4/8/12/16/20/24/32dp. Viền artwork nhỏ, card trung bình và banner lớn dùng các token shape 10/16/24dp. Các nút dùng shape mặc định Material 3, vùng chạm mục tiêu 48dp. Settings và player audio cuộn dọc. Player video ngang có panel điều khiển bên cạnh vùng IFrame.

## Thành phần

- **Track Card** dùng `layout/row_track.xml` và `TrackAdapter.java`. Hàng hiển thị cover, title, artist hoặc kênh, thời lượng, nguồn và trạng thái đang phát. Nút thao tác và nhấn giữ đi vào Android ContextMenu khi có lệnh thực.
- **Artwork** dùng thumbnail thật hoặc cover gắn trong file. `drawable/artwork_placeholder.xml` là hình sóng trừu tượng dùng trong lúc tải, thiếu ảnh hoặc tải lỗi. Banner và panel dùng drawables/theme tokens chung.
- **Search** dùng TextInputLayout có clear action, Chip nguồn, tiến trình, trạng thái văn bản, retry và load more. Bố trí YouTube branding theo nguồn. Fixture có nhãn và chỉ có trên debug.
- **Button** dùng Material primary hoặc `Widget.NgheNhac.Secondary`. Toolbar và mini-player có icon vector, nút icon có content description. Hệ màu và text appearance tái dùng cho section, thông tin playlist và empty state.
- **Chuyển động** gồm splash do hệ thống, fade tab, ripple, crossfade artwork, mini-player hiện, phản hồi play/pause và thay đổi bộ đếm yêu thích. Dùng animator hữu hạn, tôn trọng cấu hình animator trên API 26+.
- **Icon** tái sử dụng bộ vector trong `res/drawable`. Các chức năng chưa triển khai như Shuffle, Repeat và Queue chưa xuất hiện như nút. Mở rộng card album/playlist khi có nội dung và thao tác thực.

[Android SplashScreen](https://developer.android.com/develop/ui/views/launch/splash-screen) · [Yêu cầu YouTube IFrame](https://developers.google.com/youtube/terms/required-minimum-functionality)
