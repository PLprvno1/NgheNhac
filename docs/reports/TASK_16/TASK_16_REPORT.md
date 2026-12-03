# TASK 16 – Library Experience

**Ngày:** 02/12/2026. **Baseline:** TASK 15 FINAL (chưa commit). Không commit, push hay release.
**Trạng thái:** **PASS** trong phạm vi kiểm thử có chọn lọc. Room giữ v3, không thêm dependency, không sửa resolver stream/download.

## Tái sử dụng (đã có sẵn)
- Phạm vi Tất cả, Playlist, Đã lưu; Yêu thích và Nhạc đã tải (Offline) qua các hàng sẵn có.
- Tìm kiếm có chuẩn hóa tiếng Việt (`LibraryText.normalize`, TASK 14).
- `PlaylistDialogs` và `PersonalLibrary.add` (transaction Room, chống trùng); `LibraryDao.setFavorite`.
- `PersonalViewModel.playMixed` (MixedQueue TASK 15B.3) cho Play All/Shuffle; `TrackAdapter`, `NativeTrackMenu`, `PersonalRows`; layout Playlist detail; cache ảnh `Ui.cover`.

## Tính năng mới
1. **Phân loại:** chip **Bài hát · Nghệ sĩ · Album · Thư mục** (cùng Tất cả, Playlist, Đã lưu).
   - Nhóm chỉ gồm bài LOCAL, nên metadata SoundCloud không lọt vào. Mỗi bài thuộc đúng một nhóm và không bị gộp.
   - Nghệ sĩ: khớp không phân biệt hoa/thường nhưng không bỏ dấu ("Đen" khác "Den").
   - Album: tên album trong cùng một thư mục.
   - Thư mục: `RELATIVE_PATH` lấy từ một truy vấn MediaStore gộp (`LocalMusicProvider.facts()`).
   - Nhóm "Không rõ …" luôn đứng cuối.
2. **Trang chi tiết** Nghệ sĩ/Album/Thư mục (`LibraryGroupActivity`): ảnh bìa, số bài, tổng thời lượng, Phát tất cả, Phát ngẫu nhiên, chọn nhiều bài. Nhóm hết bài (file bị xóa) có thông báo riêng.
3. **Sắp xếp:** theo Tên bài, Nghệ sĩ, Album, Thời lượng, Ngày thêm (MediaStore `DATE_ADDED`), kèm Tăng dần/Giảm dần. Giá trị thiếu luôn ở cuối. Playlist và Đã lưu dùng cùng lựa chọn (tên hoặc ngày).
4. **Giữ trạng thái:** phạm vi và kiểu sắp xếp lưu trong prefs `library_filters` (tự chuyển đổi tùy chọn `order` cũ); từ khóa tìm kiếm giữ trong ViewModel theo Activity.
5. **Chọn nhiều bài** (`TrackSelection`):
   - Bắt đầu bằng nhấn giữ một bài hoặc mục menu "Chọn nhiều bài"; chạm để bật/tắt chọn; có Chọn tất cả và Bỏ chọn; Back thoát chế độ chọn.
   - Thao tác: Phát; Hàng đợi (giữ thứ tự); Yêu thích (`LibraryDao.setFavorites`, một transaction); Playlist (`PlaylistDialogs.add(List)`, một playlist chỉ đánh dấu "đã có" khi chứa đủ mọi bài đã chọn).
   - Chọn theo TrackKey; bài biến mất khỏi danh sách thì tự bỏ chọn.
   - Không có xóa file hàng loạt.

## Lỗi phát hiện và sửa trong task
- Test chi tiết nhóm: `ViewHolder` bị `null` sau thao tác chọn (adapter đang rebind). Đây là lỗi harness, không phải lỗi sản phẩm; đã sửa test và chạy lại đạt. UI thật hiển thị đúng (ảnh 02).
- Lint tăng 9 cảnh báo do code mới (`/sdcard`, `plurals`, `notifyDataSetChanged`, chuỗi không dùng, RTL). Đã sửa hết, lint trở về **0 lỗi / 11 cảnh báo**.

## Kết quả
Demo và Standard: unit test **92/92**, lint **0 / 11**. Instrumentation: Demo **6/6** (gồm 1 lần chạy lại sau khi sửa harness) cộng 2/2 trên APK bàn giao; Standard **3/3**. E2E UI: **PASS**. Chi tiết trong [TEST_RESULTS](TEST_RESULTS.md).

## Dữ liệu và bàn giao
Room v3 `integrity ok`. So sánh **từng dòng** với bản sao DB lúc baseline: 0 dòng thiếu, 0 dòng thừa ở 9 bảng nghiệp vụ. Toàn bộ prefs trùng từng byte bản sao lưu (`library_filters.xml` do test tạo đã được xóa). APK Demo `7289c6e2…` đã cài và mở được, SHA-256 khớp.

[CHANGELOG](CHANGELOG.md) · [Giới hạn](KNOWN_LIMITATIONS.md) · [Việc người dùng cần làm](USER_ACTION_REQUIRED.md)

Dừng tại TASK 16.
