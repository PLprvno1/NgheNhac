# TASK 06 · Thư viện âm nhạc cá nhân

NgheNhac có playlist cục bộ với ảnh tự động hoặc ảnh chọn qua Android, thêm nhiều bài, kéo thả, Play All và Shuffle Play. Thư viện có tìm kiếm tiếng Việt có dấu và không dấu, bộ lọc và đường vào Yêu thích, Nghe gần đây. Full Player, Search, Thư viện và Playlist Detail nối vào cùng trạng thái Favorite. Continue Listening dùng queue và vị trí đã lưu của Media3.

Room nâng từ 1 lên 2, giữ các bảng nhạc, favorite, mốc lịch sử và playlist cũ. Listening Events ghi thời gian thực từ Media3 trên thiết bị. Khi tua hoặc phát nhanh, tiến độ nội dung và số giây nghe được tính riêng. Lịch sử cho xem từng lượt local, nhóm ngày và xóa có xác nhận.

Bookmark SoundCloud và YouTube được lưu riêng theo nguồn. NgheNhac giữ nhãn người dùng và định danh công khai cần để mở lại bằng luồng nhúng hiện có. Thời hạn 30 ngày áp dụng với bookmark YouTube. Phạm vi phát debug/foreground của SoundCloud tiếp tục áp dụng. [Căn cứ và phạm vi](ONLINE_SAVED_LINKS_REVIEW.md)

Bản debug được cài cập nhật trên Pixel_4 API 37. Các thử nghiệm dùng dữ liệu tổng hợp cục bộ và provider công khai. Chi phí phát sinh 0 đồng. [Kết quả kiểm thử](TEST_RESULTS.md) · [Ảnh emulator](screenshots/) · [Migration](DATABASE_MIGRATION.md)
