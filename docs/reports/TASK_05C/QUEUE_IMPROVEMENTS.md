# Hàng đợi

Hàng đợi chia theo Đang phát, Phát tiếp theo và thứ tự trước bài hiện tại. Phần trước bài không khẳng định các mục đó đã được nghe vì người dùng có thể bắt đầu giữa danh sách. Khi bật Repeat All, phần này hiện dưới tên Phát lại sau khi hết hàng đợi. Khi bật Repeat One, màn hình giải thích rằng bài hiện tại sẽ lặp và các mục khác vẫn chọn được bằng tay.

Thẻ nhạc dùng ảnh 52dp, hai dòng tên, nghệ sĩ và trạng thái. Bài hiện tại có chữ xanh và biểu tượng. Tổng thời lượng sắp phát chỉ hiện nếu mọi mục trong lượt kế tiếp đều có thời lượng. Số mục và thứ tự đọc từ Timeline và Shuffle Order thực của Media3.

Người dùng có thể nhấn bài để phát, dùng menu để di chuyển hoặc xóa và kéo bằng tay nắm. Chỉ các mục sắp phát trong đoạn có thể chỉnh mới kéo được. Clear vẫn cần xác nhận và giữ bài hiện tại, cũng như các mục ở phần lặp khi áp dụng. Entry UUID và thao tác Play Next/Add to Queue từ menu bài cục bộ dùng lại nghiệp vụ TASK 04. Library, Favorites, Local Search và Recently Played chuyển danh sách đang duyệt vào `NativePlayback.play` khi chọn bài. Chỉ mở danh sách không thay Timeline.
