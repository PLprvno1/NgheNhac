# Giới hạn – TASK 16

1. **Album** được nhận diện theo tên album trong cùng một thư mục, vì MediaStore của app chưa đọc `ALBUM_ARTIST`. Album trùng tên ở hai thư mục sẽ thành hai nhóm.
2. **Nghệ sĩ** không bỏ dấu khi nhóm, nên "Den" và "Đen" là hai nghệ sĩ (cố ý, để tránh ghép nhầm). Tìm kiếm thì vẫn không phân biệt dấu.
3. **Thư mục và Ngày thêm** chỉ có cho file trong MediaStore. File nhập qua SAF nằm trong nhóm "Tệp đã nhập / không rõ thư mục" và không có ngày thêm (luôn xếp cuối).
4. **Hàng đợi hàng loạt** cần đã có phiên phát; nếu chưa, app báo "Hãy phát một bài trước".
5. **Không có** xóa file hàng loạt, sửa tag/metadata, hay thao tác hàng loạt cho SoundCloud trong thư viện thiết bị (SoundCloud vẫn ở Yêu thích, Playlist và Lịch sử).
6. Chế độ chọn nhiều bài có trong **Bài hát**, **Tất cả** và **trang chi tiết nhóm**; chưa có trên Yêu thích/Playlist (các màn hình này giữ thao tác cũ).
