# CHANGELOG – TASK 16

## Mới
- `data/local/LibraryFacts` (record thư mục và ngày thêm).
- `ui/library/LibraryGroups`: nhóm Nghệ sĩ/Album/Thư mục; comparator 5 khóa, tăng/giảm, giá trị thiếu ở cuối.
- `ui/library/LibraryGroupActivity`: trang chi tiết nhóm, đã khai báo trong `AndroidManifest.xml`.
- `ui/library/TrackSelection`: chọn nhiều bài và các thao tác hàng loạt.
- `res/layout/bar_track_selection.xml`, `res/values/strings_library_experience.xml` (chuỗi và plurals tiếng Việt).

## Sửa
- `data/local/LocalMusicProvider`: `facts()` (một truy vấn MediaStore `RELATIVE_PATH`/`DATA`, `DATE_ADDED`) và `folder()`.
- `data/repository/MusicRepository`: `libraryFacts()`, `setFavorites(List, boolean)`.
- `data/database/LibraryDao`: `setFavorites(...)` có `@Transaction`, bọc lại logic `setFavorite` sẵn có.
- `ui/library/LibraryViewModel`: facts, `loaded()`, trạng thái phạm vi/sắp xếp lưu bền (chuyển đổi `order` cũ), `query`.
- `ui/library/LibraryFragment`: chip mới, hàng nhóm, menu sắp xếp mới, mục chọn nhiều bài, thanh chọn, Back thoát chế độ chọn, khôi phục trạng thái.
- `ui/library/PlaylistDialogs`: `add(host, List<MusicTrack>)`; khi chọn nhiều bài, mục "đã có" xét theo giao các playlist chứa từng bài.
- `ui/TrackAdapter`: hỗ trợ chọn (chỉ bật khi màn hình gắn `TrackSelection`); trạng thái checked của card; rebind bằng `notifyItemRangeChanged`.
- `res/layout/fragment_library.xml`: gắn thanh chọn. `res/values/strings_personal.xml`: bỏ `personal_filter_device` không còn dùng.

## Test
- Unit: `ui/library/LibraryGroupsTest` (3 test), `data/local/LibraryFolderTest` (1 test).
- Instrumentation: `ui/library/Task16LibraryTest` (4 test). Test tự khôi phục favorites, playlist, `local_tracks` và lịch sử nghe.
