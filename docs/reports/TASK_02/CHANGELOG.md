# Thay đổi TASK 02

- Cập nhật `values/{colors,themes,styles,dimens,strings_design}.xml`, palette đêm, theme splash API 31+ và fallback trước API 31. Logo sóng âm dùng drawable vector, adaptive icon và launcher WebP legacy cùng nhận diện.
- Thiết kế lại layout của MainActivity, Home, Search, Library, Favorites, Audio Player, YouTube Player và Settings. Bổ sung variant YouTube ngang. Các layout chính có dữ liệu Preview qua `tools:`.
- Home tạo Chip thể loại bằng Java, điền từ khóa vào Search. Search thay Spinner bằng Chip, có nút xóa và giữ fixture ở debug. Library và Favorites dùng số thực, nút làm mới hoặc mở Thư viện, ContextMenu và SubMenu hiện có.
- Mini Player có cover, nghệ sĩ, tiến trình và Next khi khả dụng. Audio Player dùng controls MediaController hiện có. YouTube Player nhận title/kênh qua Intent và giữ IFrame hiện tại.
- `Appearance.java` lưu chế độ app. `Ui.java` phục vụ system bar, ảnh, chuyển động và Intent. `TrackAdapter.java` gắn nguồn, hành động và trạng thái theo Media3.
- Khi bàn phím tìm kiếm mở, bố cục dành chỗ cho kết quả bằng cách thu gọn thanh điều hướng, mini-player, tiêu đề và thao tác tải thêm. Các thành phần trở lại khi bàn phím đóng.
- Smoke test nhận cả ảnh bitmap tĩnh và TransitionDrawable. Dọn resource PoC đã hết dùng, thay style không được hỗ trợ sau lần build đầu. Giữ nguyên dependency, Media3 Service, Room schema, package, ký debug và key.
- Gradle dùng JDK 25 đầy đủ trên máy khi VS Code runtime thiếu `jlink`. Tham số chỉ áp dụng cho lệnh build của Task.
