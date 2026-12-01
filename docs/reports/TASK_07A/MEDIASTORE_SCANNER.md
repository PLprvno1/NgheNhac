# Quét và lưu nhạc trên thiết bị

Android 10+ dùng MediaStore Audio, external_primary, MIME audio/mpeg, RELATIVE_PATH Music/NgheNhac/ và IS_PENDING. Tên tệp gồm tiêu đề đã lọc và hậu tố UUID. Cột kích thước từ provider được đối chiếu với byte đã tải, sau đó dùng URI của MediaStore để phát, chia sẻ và ghi lịch sử. Android 7–9 dùng thư mục Music của app cùng FileProvider và đổi tên tệp tạm sau khi ghi. [Android shared media](https://developer.android.com/training/data-storage/shared/media)

Scanner đọc MediaStore audio aggregate và dùng URI của từng volume, bao gồm Download khi hệ thống đã index. Không dùng điều kiện IS_MUSIC. Danh sách có thể ẩn ringtone/alarm/notification và hiển thị định dạng gốc, thời lượng cùng kích thước. ContentObserver debounce 500 ms, refresh khi quay lại, chọn quyền, bấm quét và sau khi có bản tải mới. Query chạy trên worker.

READ_MEDIA_AUDIO trên Android 13+, READ_EXTERNAL_STORAGE trên Android cũ, cộng quyền đọc SAF bền vững cho file và cây thư mục. Khi thiếu quyền, mục thuộc app và tài liệu được cấp quyền vẫn có thể đọc. Bản tải ưu tiên đúng TrackKey của MediaStore. SAF đối chiếu URI alias và inode để loại bản trùng. Hai tệp riêng có cùng tên vẫn là hai mục.

App xác nhận trước khi xóa bản tải, chặn xóa nếu TrackKey còn trong queue. File MediaStore ngoài quyền sở hữu dùng hộp xác nhận hệ thống trên Android 11+. Tệp SAF giữ theo quyền đã cấp.

