# TASK 04G · SoundCloud trong NgheNhac

Ngày 28/11/2026 · Pixel_4 API 37 · Chi phí 0 đồng.

NgheNhac có lối vào **SoundCloud** từ Trang chủ, danh mục tuyển chọn 32 mục, lọc thể loại, tìm theo tên hoặc uploader, nút mở tìm kiếm SoundCloud chính thức, nhập URL và nhận chia sẻ từ Android. Bốn tab hiện có tiếp tục hoạt động với navigation của ứng dụng.

Trên bản debug, liên kết được mở trong trình phát Widget riêng. Đã quan sát bài Việt **Lạ Lùng** và bài quốc tế **Happier** thực sự chạy trên Emulator. Phần Playlist hiển thị các mục do Widget cung cấp. Màn phát phân biệt preview và giữ vị trí bài thường khi tạm rời màn. Người dùng chủ động bấm phát lại.

Phương án phân phối dùng liên kết mở trên SoundCloud. Phạm vi Widget trong sản phẩm đa nguồn vẫn cần xác minh trước khi bật mặc định, vì điều khoản API nêu giới hạn với trải nghiệm gộp phát nhiều nguồn. Widget và Activity phát nhúng chỉ được đóng gói trong debug. [Điều khoản SoundCloud](https://developers.soundcloud.com/docs/api/terms-of-use#content-and-privacy) · [SoundCloud Help về nhúng](https://help.soundcloud.com/hc/en-us/articles/115003453587-Embedding-a-track-or-playlist)

Xem [kết quả kiểm thử](TEST_RESULTS.md), [Discovery](SOUNDCLOUD_DISCOVERY.md), [giao diện](SOUNDCLOUD_UI_DESIGN.md), [Intent](NAVIGATION_AND_INTENTS.md), [vòng đời](PLAYBACK_LIFECYCLE.md) và [giới hạn](KNOWN_LIMITATIONS.md).
