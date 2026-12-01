# Giao diện SoundCloud

Chip SoundCloud nằm trong khu vực khám phá của Trang chủ. Màn riêng sử dụng MaterialToolbar, TextInputLayout, chip nhóm, MaterialCardView và RecyclerView theo kích thước và kiểu chữ TASK 02. Ô tìm danh mục ở phía trên, dưới là mở tìm kiếm chính thức, panel nhập liên kết và nhóm lọc. Kết quả rỗng và lỗi đọc danh mục có thông báo riêng.

Trình phát debug đặt tên bài và uploader dưới header SoundCloud. Widget hiển thị nguyên trạng với logo, artwork và điều khiển riêng của SoundCloud. Hàng điều khiển Android có một nút phát/tạm dừng, tua cho bài thường, Previous/Next khi có playlist, mở nguồn và chia sẻ permalink. Nút mở nguồn ưu tiên permalink công khai của bài hiện tại nếu Widget cung cấp. Nút chia sẻ gửi liên kết đã mở, gồm cả link playlist. Seek có content description, nút quay lại có nhãn và transition của panel nhập link tôn trọng cài đặt animation sẵn có.

Playlist mở bên dưới Widget trong cùng Activity. Mỗi hàng có số thứ tự và uploader nếu API cung cấp. Dòng đang chọn ghi **Bài hiện tại** và cuộn tới index khi Widget báo chuyển bài. Widget được tạm dừng nếu bị cuộn ra ngoài vùng nhìn thấy.

Preview hiện nhãn và thông báo kết thúc riêng. Thời gian preview hiển thị thời gian đã phát, vì thời lượng công bố có thể là toàn bộ bản gốc. Đường mở SoundCloud luôn có trên màn phát.
