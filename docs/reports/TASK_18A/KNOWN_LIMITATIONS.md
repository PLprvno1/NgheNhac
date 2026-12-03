# Giới hạn – TASK 18A

1. **Tên file không có khoảng trắng** (ví dụ `Chopin.Nocturne.Es-Dur.opus.9.2.ogg`) vẫn bị ngắt giữa từ khi xuống dòng. Đây là hành vi của TextView; app không tự đổi tên hiển thị.
2. **Full Player:** thời gian vẫn hiển thị kiểu "00:17 / 03:59" ở giữa. Chưa tách thành thời gian đã phát bên trái và tổng thời gian bên phải để tránh đổi logic `binding.time` (Visualizer dùng chung chuỗi).
3. **Full Player ngang:** nút Lời bài hát/Hàng đợi nằm sát mép dưới trên Pixel 4, cần cuộn nhẹ (màn hình vẫn là `ScrollView`).
4. **Ảnh bìa SoundCloud** có viền xám sẵn trong ảnh gốc (ví dụ bộ Scott Buckley). App không cắt hay chỉnh ảnh.
5. **Toolbar màn hình phụ:** Player và Lyrics căn giữa tiêu đề; Queue, Settings và Download Manager căn trái (mặc định Material). Chưa thống nhất vì cần đổi nhiều màn hình ngoài P0.
6. **Thẻ Wrapped:** chữ tiêu đề trong thẻ chưa đậm như các tiêu đề khác. Đây là P1 nên giữ nguyên để không đụng phần tạo ảnh chia sẻ.
7. Không có tối ưu hiệu năng sâu (dành cho TASK 18B).
