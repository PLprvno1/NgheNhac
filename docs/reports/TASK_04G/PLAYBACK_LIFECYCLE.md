# Vòng đời phát và điều phối nguồn

Màn player giữ một WebView. Mở, thu gọn và điều khiển RecyclerView playlist giữ nguyên phiên khi Widget vẫn hiển thị. Dữ liệu danh sách lấy qua `getSounds()`, tối đa 1.000 mục, chuyển thành tiêu đề và uploader để dựng hàng. Vị trí hiện tại dùng getter và sự kiện của Widget.

Khi Android dừng hiển thị Activity, WebView bị tháo và quyền player nhúng được nhả. Quay lại tạo Widget với autoplay tắt. Với bài thường, vị trí và index được lưu trong Activity hoặc state hệ thống để người dùng có thể bấm phát tiếp. Chỉ gửi seek sau sự kiện PLAY và cùng index. Preview giữ giới hạn do SoundCloud cấp và kết thúc tự nhiên.

SoundCloud dùng cơ chế giữ quyền nhúng của TASK 04F. Khi Widget nhận quyền, nguồn local tạm dừng, lệnh phát native bị chặn và phiên nhúng trước được dừng. Việc quay lại nguồn trước vẫn cần thao tác người dùng. Playlist SoundCloud không đi qua Media3 hoặc Playback Snapshot.

Mini Player, notification và background audio SoundCloud ở trạng thái **NOT_TESTED**. PoC foreground dùng Widget hiển thị. Công cụ điều khiển hiện tại của MediaSession chỉ áp dụng cho Media3.

Đã đánh giá bookmark. Một triển khai sau có thể lưu permalink do người dùng chọn, nhãn do người dùng đặt, nguồn và thời điểm lưu. TASK 04G dùng danh mục tĩnh và state phiên, nên lưu bookmark và Room migration chưa cần.
