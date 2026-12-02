# Acceptance matrix
Ngày 01/12/2026. PASS chỉ cho action được mô tả; không áp dụng cho toàn tính năng.
| ID / action | Expected | Actual | Status | Evidence |
|---|---|---|---|---|
| U01 Home bottom tab | Hiện Home | Continue/Daily Mix/history hiện | PASS | screenshots/home.png, logs/ui-home.xml |
| U02 Search bottom tab | Hiện Search | Nguồn/query/history hiện | PASS | screenshots/search.png |
| U03 Library bottom tab | Hiện Library | Cards/playlist hiện | PASS | screenshots/library.png |
| U04 Favorites bottom tab | Empty state hợp lý | 0 bài, Library/Discover CTA | PASS | screenshots/favorites.png |
| U05 Offline mini/online ownership | Ẩn native parked queue | Assertion đạt | PASS | demo/standard instrumentation |
| U06 Offline pending reload on stop | Bỏ callback cũ | generation invalidation source fixed | PARTIAL | OfflineMusicActivity diff; race test chưa có |
| U07 Theme light/dark/system | Màn không finish/crash | Instrumentation đạt, preference restored | PASS | demo-instrumentation.log |
| U08 Audio focus/manual pause/sleep | Pause đúng, không tự resume sau user pause | Instrumentation đạt | PASS | demo-instrumentation.log |
| U09 Lyrics offset | LRC offset isolated save/read | Đạt trong temporary key, xóa sau test | PASS | demo-instrumentation.log |
| U10 EQ/visualizer/stats/mix/wrapped | Mở được screens | Launch assertions đạt; chưa test mọi action | PARTIAL | demo-instrumentation.log |
| U11 Snapshot corrupt/future | Không crash, normalize | Test isolated prefs đạt | PASS | demo/standard instrumentation |
| U12 Artwork/drag accessibility | Bound decode, click/drag | Assertions đạt | PASS | Task09UiTest chạy mới |
| U13 Local accented search | Matching | Test mới có điều kiện fixture hiện hữu | PARTIAL | Task09UiTest; không giả định mọi dataset |
| U14 YouTube/SoundCloud online | Progress thật | Chưa chạy live mới | NOT_TESTED | Không dùng TASK10 PASS thay thế |
| U15 Favorite/playlist CRUD | Đồng bộ các màn | Chưa chạy thao tác mới | NOT_TESTED | backlog |
| U16 History/Smart Playlist/Wrapped contents | Chính xác theo events | Mới kiểm tra launch | PARTIAL | screen smoke |
| U17 Download new/cancel/retry/offline | MP3 thật/state đúng | Chưa tải mới ở task12 | NOT_TESTED | TASK13 backlog |
| U18 Full player/queue/seek/next | Controls đúng | Không chạy lại full native queue suite | NOT_TESTED | TASK10 baseline chỉ tham chiếu |
| U19 Settings menus/back/accessibility | Mọi action đáp ứng | Chưa kiểm đủ | NOT_TESTED | backlog |
| U20 Mất mạng/file thiếu/rapid actions | Recovery đúng | Chưa chạy mới | NOT_TESTED | backlog |
