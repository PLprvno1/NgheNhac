# UX improvements
- Mini player trong Nhạc offline chỉ hiện khi native là nguồn active. Trước sửa, queue parked có TrackKey vẫn tạo mini player khiến người dùng hiểu sai nguồn đang nghe; sau sửa đồng nhất MainActivity.
- Callback reload cũ bị invalidated khi màn hình stop; tránh dữ liệu lùi sau quay lại nhanh.
- Không thay màu/layout, schema, engine hoặc API.
- Loading/error/empty ở Search và Favorites đã đọc source/quan sát, nhưng chưa nghiệm thu mọi biến thể. Không tuyên bố đã sửa tất cả.
