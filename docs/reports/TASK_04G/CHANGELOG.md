# Changelog TASK 04G

- Thêm chip SoundCloud trong Trang chủ và màn Discovery riêng từ nguồn đó.
- Thêm 32 permalink tuyển chọn, lọc nhóm nhạc, tìm có dấu hoặc không dấu và nút chuyển sang trang tìm kiếm SoundCloud.
- Thêm nhập permalink, dán clipboard theo thao tác, xử lý tham số tracking và redirect chính thức của liên kết rút gọn.
- Thêm điểm nhận ACTION_SEND text/plain cho SoundCloud. Bản debug mở Widget ở trạng thái chờ; luồng phân phối đưa link đã nhận vào màn Discovery.
- Bỏ launcher riêng của SoundCloud bản debug. Thêm header, nguồn, uploader, chia sẻ permalink, Retry, thông báo preview và RecyclerView playlist trong trình phát.
- Giữ vị trí bài thường qua background ngắn. Điều phối Media3 và YouTube qua cơ chế đã kiểm chứng trong TASK 04F.
