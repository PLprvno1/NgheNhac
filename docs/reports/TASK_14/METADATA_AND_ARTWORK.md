# Metadata và artwork

- YouTube giữ title, kênh và thumbnail từ snippet. Mỗi trang làm giàu thời lượng, khả năng nhúng và giới hạn khu vực theo lô. Lỗi batch giữ kết quả tìm kiếm và hiển thị nhãn metadata một phần. Màn chi tiết kênh/playlist vẫn lấy dữ liệu đầy đủ qua endpoint hiện có.
- SoundCloud giữ permalink và thứ hạng, rồi bổ sung title, tác giả và thumbnail công khai từ oEmbed khi có. Thời lượng và album được để trống nếu nguồn thiếu trường xác thực.
- Với thiết bị, khi ID hoặc alias MediaStore chính xác trùng, title, nghệ sĩ, album, duration và artwork có giá trị từ Room được ưu tiên. Dữ liệu đọc được đi qua các model hiện hành tới Library, Search, Playlist và Player. Tên tương tự chỉ là điều kiện để cân nhắc đối chiếu file identity trong đường SAF cũ; nội dung khác không bị nhập chung. Việc hợp nhất diễn ra lúc đọc, không cập nhật hàng Room.
- Artwork giữ placeholder khi URL lỗi, cover nhúng thiếu hoặc hàng đã bị recycle. Cùng khóa ảnh chỉ có một tác vụ tải đang chạy, có giới hạn byte ảnh mạng và mẫu decode. ImageView và callback chờ được tham chiếu yếu. Khi đổi bind hoặc xóa cache, callback cũ bị loại.
