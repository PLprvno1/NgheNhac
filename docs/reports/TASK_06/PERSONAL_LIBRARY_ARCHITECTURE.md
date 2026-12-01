# Thư viện cá nhân

`MusicRepository` tiếp tục xử lý dữ liệu nhạc và favorites. `PersonalLibrary` dùng cùng `LibraryDao` cho playlist, bookmark và lịch sử. LiveData Room cập nhật danh sách. `PersonalViewModel` chuyển thao tác ghi và xác minh URI sang `libraryWorker`. Adapter dùng DiffUtil. Artwork dùng worker ảnh riêng và bộ đệm giới hạn.

Tìm trong Thư viện lọc danh sách cục bộ theo tên playlist, tên bài, nghệ sĩ, album và nhãn bookmark. Chuẩn hóa Unicode bằng NFD, bỏ dấu kết hợp, quy đổi đ, dùng chữ thường nhất quán. Thao tác nhập nhạc vẫn dùng SAF hoặc MediaStore. Bản lưu lựa chọn sort ở Thư viện, Yêu thích và Playlist Detail dùng preferences riêng. Sort mới/cũ chỉ xuất hiện ở nơi có thời điểm thực.

Home đọc playlist, favorite và Recently Played từ dữ liệu cá nhân. Continue Listening dùng chính media ID đang khôi phục của Media3 và vị trí từ snapshot. Card chỉ hiện khi có bài đã kiểm tra đọc được, đang dừng, seek được và còn vị trí để tiếp tục. Nút Play dùng lại queue thay vì dựng danh sách mới. Lịch sử, thư viện, lời và snapshot nằm trên thiết bị. Quy tắc Android Auto Backup và chuyển thiết bị loại database, thư mục lời, snapshot và lịch sử tìm kiếm.
