# Kiến trúc phát nhạc

## Quyền sở hữu playback

`AudioPlaybackService` sở hữu một ExoPlayer và một MediaSession native. Timeline của Media3 chứa các mục audio cục bộ. Mỗi lần thêm có mã mục UUID độc lập. TrackKey vẫn định danh nội dung và dùng chung với Thư viện, Yêu thích và Nghe gần đây. Queue Editor, Mini Player và Full Player dùng cùng `NativePlayback` và kết nối MediaController theo vòng đời Activity. Trạng thái hàng đợi được phát khi Timeline, bài hiện tại, Shuffle hoặc Repeat thay đổi. Thanh tiến độ cập nhật riêng.

Các thao tác sửa hàng đợi gửi bằng custom command của MediaSession dành cho controller của ứng dụng. Service kiểm tra ID mục và ID neo theo Timeline hiện hành. Android media controls dùng lệnh Media3 cho phát, dừng, tua và chuyển bài. Audio Focus, Audio Becoming Noisy, wake mode và đường foreground notification vẫn do service và Media3 điều phối.

## Shuffle và vị trí

Thứ tự gốc là index vật lý trong Timeline. Thứ tự trộn là hoán vị Media3. Lúc bật Shuffle, app đưa bài hiện tại lên đầu lượt phát và giữ thứ tự ngẫu nhiên còn lại do Media3 tạo. Trong chế độ này, chèn tiếp theo, thêm cuối và đổi vị trí sắp phát cập nhật hoán vị bằng `setShuffleOrder`. Khi tắt Shuffle, thứ tự gốc hiện lên cùng bài và vị trí đang nghe. [Media3 Playlists](https://developer.android.com/media/media3/exoplayer/playlists) · [ExoPlayer](https://developer.android.com/reference/androidx/media3/exoplayer/ExoPlayer)

## Lưu và khôi phục

`PlaybackSnapshot` lưu JSON có phiên bản vào SharedPreferences riêng. Snapshot giữ ID mục, content URI, metadata hiển thị, thứ tự gốc và hoán vị, ID bài hiện tại, vị trí, Shuffle, Repeat và thời điểm lưu. Service chụp dữ liệu trên luồng Player, gộp sự kiện gần nhau, và ghi ngoài luồng giao diện theo thứ tự trên một executor. Tiến trình đang phát lấy mẫu mỗi 5 giây.

Khi service khởi động, worker kiểm tra URI có đọc được và giới hạn vị trí theo thời lượng. Controller đợi xác nhận khôi phục trước khi gửi thao tác đầu. Snapshot khôi phục ở trạng thái Pause. Mục thất lạc hoặc hết quyền bị bỏ qua và người dùng nhận thông báo. Snapshot dành cho thiết bị hiện tại, nằm ngoài cloud backup và device transfer. Room vẫn ở schema 1.

## YouTube foreground

Nguồn Home, Search, Channel và Playlist chuyển phần danh sách video đã tải vào phiên trong bộ nhớ. YouTube Player sử dụng IFrame. Danh sách ID có giới hạn và chỉ gồm những mục có thể thử nhúng. IFrame giữ điều khiển gốc. Nút trước/sau nằm ngoài vùng video. Trình phát chỉ nạp khi Activity foreground, có focus và vùng nhìn thấy phù hợp. Khi rời foreground, app pause và tháo IFrame. Native tạm dừng khi vào YouTube, từ chối lệnh phát xung đột và giữ vị trí cùng Timeline khi quay lại. [IFrame API](https://developers.google.com/youtube/iframe_api_reference) · [Yêu cầu chức năng tối thiểu](https://developers.google.com/youtube/terms/required-minimum-functionality)
