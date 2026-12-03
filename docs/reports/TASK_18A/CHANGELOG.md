# CHANGELOG – TASK 18A

## Mới
- `res/color/chip_stroke.xml`: viền chip (được chọn: `ds_primary`, chưa chọn: `ds_line`).
- `res/layout-land/activity_audio_player.xml`: Full Player ngang 2 cột, cùng bộ id với layout dọc.
- Style `Widget.NgheNhac.Chip.Choice` và `TextAppearance.NgheNhac.PlayerTitle` trong `res/values/styles.xml`.
- `ui/Ui.styleChoice(Chip)`: helper chip dùng chung.
- Test `androidTest/.../ui/Task18AUiTest.java` (4 ca, chỉ inflate layout, không đụng dữ liệu).

## Sửa
- `res/layout/fragment_home.xml`: chip dùng `Widget.NgheNhac.Chip.Choice`; "Nghe gần đây" và "Xem tất cả" cùng một dòng.
- `res/layout/fragment_search.xml`, `res/layout-land/fragment_search.xml`: gộp `status`, `retry` và `refresh_search` vào 1 hàng ngang.
- `res/layout/row_online_result.xml`: lề 4 dp, ảnh bìa 56 dp, subtitle 1 dòng.
- `res/layout/row_track.xml`: lề ngang 8 dp, subtitle 1 dòng.
- `res/layout/activity_audio_player.xml`: tiêu đề dùng `PlayerTitle`, tối đa 2 dòng.
- `res/layout/fragment_library.xml`, `fragment_favorites.xml`: ô tìm có icon tìm kiếm.
- `res/layout/activity_offline_music.xml`: thay `EditText` bằng `TextInputLayout`/`TextInputEditText` theo `Widget.NgheNhac.Search`. Id `query` giữ nguyên.
- `ui/library/LibraryFragment.java`, `ui/search/SearchFragment.java`, `ui/player/AdvancedPlaybackView.java`: dùng `Ui.styleChoice`. LibraryFragment còn gán icon cho 4 lối tắt.
- `ui/library/PersonalRows.java`: `Row.icon(drawable, tint)`; hàng có icon bỏ tải ảnh bìa đang chờ (`setTag(null)`); hàng thường khôi phục scale, padding và nền.
- `ui/player/QueueActivity.java`: ẩn `queue_badge` khi trùng tiêu đề nhóm; đặt `stateDescription` cho TalkBack.
- `ui/personal/PersonalizationActivity.java`: `button()` tạo nút tonal (`ds_raised`/`ds_ink`), margin tính theo dp. Áp dụng cho cả Wrapped.

## Không đổi
Room schema v3, resolver stream/download, thuật toán Recommendation, dependency, Media3/ExoPlayer/MediaSession.
