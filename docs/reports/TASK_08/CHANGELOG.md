# Thay đổi TASK 08

- Thêm ui/personal/RecommendationEngine, PersonalizationModel, PersonalizationActivity, WrappedActivity.
- Thêm activity_personal.xml và các string/màu quick access DayNight.
- HomeFragment/fragment_home: panel cá nhân, bốn tile, Daily Mix, Wrapped, Offline; chuyển discovery sau nội dung local.
- Settings: lối vào Cá nhân hóa và Wrapped. Library menu: Wrapped/Daily Mix.
- LibraryDao: favoriteKeys() đọc dữ liệu; không đổi schema.
- ListeningStatistics: YEAR dùng Calendar từ Jan 1 đến hiện tại; màn Statistics giữ tương thích các ordinal cũ.
- Manifest: đăng ký hai Activity nội bộ, không exported.
- FileProvider: cache-path wrapped_cards cho PNG.
- Backup rules: loại personalization.xml khỏi backup/transfer.
- Thêm 7 unit test engine, 1 unit test kỳ năm; 2 instrumentation mới, chạy thêm regression Task07StatsTest.
- Thêm báo cáo/ảnh/log/ZIP TASK_08.

Không thay code NativePlayback, AudioPlaybackService, PlaybackSnapshot, Download Manager, LAME, scanner, YouTube IFrame hay SoundCloud Widget trong TASK này. Không thêm dependency/build configuration/API Key. Trạng thái Git còn nhiều thay đổi từ TASK trước; không reset, commit hoặc push.

Lỗi phát triển đã sửa: cách đóng Room test dùng finally thay AutoCloseable; lambda NativeTrackMenu dùng constructor hiện có; cache chỉ được ghi sau generation check; test harness tránh đặt biến trùng hàm top(). Đây không phải lỗi còn tồn tại trong bản nghiệm thu.
