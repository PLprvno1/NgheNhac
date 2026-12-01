# Playlist SoundCloud

Shell debug/foreground hiện tên playlist từ oEmbed và vị trí bài từ Widget. Danh sách cuộn đến bài hiện tại và dùng màu xanh, tên người đăng và trạng thái để đánh dấu. Các hàng giữ index gốc của `getSounds`, giới hạn 1.000 mục như trước. Mục thiếu dữ liệu hoặc có policy BLOCK hiện không khả dụng. Policy SNIP ghi đoạn nghe thử. Không dùng thời lượng để gắn nhãn nghe trọn.

Widget JavaScript xác nhận lại index, permalink, thời lượng và policy từ các getter khi phát. Khôi phục giữ playlist và index theo lifecycle, hiện mốc tiếp tục khi nhận diện đúng mục. Sau thao tác phát của người dùng, app chỉ tua nếu permalink và index trùng, mốc còn trong duration, policy báo ALLOW hoặc MONETIZE và lần nghe trước không nhận diện đoạn ngắn. Chọn mục khác xóa ý định khôi phục cũ. Khi Widget nằm ngoài màn hình, thao tác chọn hoặc phát chủ động cuộn về Widget trước khi phát. Rời Activity tháo Widget. [SoundCloud Widget API](https://developers.soundcloud.com/docs/api/html5-widget)
