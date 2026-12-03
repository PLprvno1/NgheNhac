# TASK 21A – Giới hạn

1. **Danh sách là kết quả tìm kiếm Tavily theo chủ đề**, không phải xu hướng hay bảng xếp hạng. Chất lượng và độ đa dạng phụ thuộc chỉ mục của Tavily; ví dụ chủ đề K-pop có thể trả về nhạc Việt.
2. **Bài preview hoặc bị chặn** vẫn có thể nằm trong danh sách, vì việc kiểm tra chỉ diễn ra lúc resolve, để tránh tốn request. Khi phát, chính sách cũ thông báo và bỏ qua bài đó.
3. **Bấm Next liên tục rất nhanh** có thể làm player dừng ở `ERROR` sau nhiều lần HTTP 403. Bấm Play là tiếp tục. Lỗi nằm trong logic khôi phục stream có sẵn (TASK 15/18B), task này không được sửa resolver.
4. **Tốn credit Tavily:** khoảng 3 request mỗi ngày (tối đa 5 nếu cần chủ đề dự phòng), cộng tối đa 4 lần "Làm mới". Khi hết credit, app hiện cache cũ hoặc thông báo hết quota.
5. **Standard:** chạm bài sẽ mở Widget SoundCloud (chính sách cũ). "Phát tất cả" trên Standard chỉ phát được bài local, nếu không có thì hiện thông báo "chỉ Widget".
6. Phần lớn bài chưa có thời lượng ("Chưa có thời lượng") cho tới khi được phát.
7. Không mở lại app Demo sau khi khôi phục dữ liệu, để giữ dữ liệu trùng từng byte (mở app sẽ tự tải danh sách khám phá và ghi prefs).
