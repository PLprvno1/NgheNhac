# Kết quả kiểm thử – TASK 18A

Pixel_4 (`emulator-5554`, Android 17). Không có thiết bị thật.

## Build (lượt cuối mỗi profile, sau lần sửa source cuối cùng)

| Profile | assemble + androidTest | Unit | Lint | Log |
|---|---|---|---|---|
| Demo | PASS | **92/92** | **0 lỗi / 11 cảnh báo** | `logs/build-demo.txt` |
| Standard (`-PdemoDownloads=false`) | PASS | **92/92** | **0 lỗi / 11 cảnh báo** | `logs/build-standard.txt` |

11 cảnh báo lint đều có sẵn từ baseline: GradleDependency×5, SetJavaScriptEnabled×2, InconsistentLayout, AndroidGradlePluginVersion, MergeRootFrame, NestedWeights. Lúc làm có phát sinh thêm 1 cảnh báo `DisableBaselineAlignment` từ layout ngang mới; đã sửa trước lượt build cuối.

## Instrumentation (`ui/Task18AUiTest`)

| Ca | Demo | Standard |
|---|---|---|
| Chip XML ở Home và chip tạo bằng code (`Ui.choice`) cùng màu nền, viền, không dấu ✓ | PASS | PASS |
| Ô tìm ở Search, Library, Favorites, Nhạc đã tải đều có icon | PASS | PASS |
| Search: `status`, `retry`, `refresh_search` cùng 1 hàng ngang (dọc và ngang) | PASS | PASS |
| Full Player ngang: ảnh bìa và cột điều khiển cùng hàng, tiêu đề tối đa 2 dòng | PASS | PASS |

Log: `logs/instrument-demo.txt`, `logs/instrument-standard.txt`.

## E2E và kiểm tra trực quan (Demo, thao tác thật)

| Bước | Kết quả | Bằng chứng |
|---|---|---|
| Home (Dark) | PASS | ảnh 01 |
| Search SoundCloud "Scott Buckley": 8 kết quả, có ảnh bìa | PASS | ảnh 02 |
| Chạm kết quả: Full Player phát "Life In Motion (CC-BY)" | PASS | ảnh 04 |
| Back: Mini Player hiện bài SoundCloud, nút Tạm dừng | PASS | ảnh 06 |
| Queue: 7 bài sắp phát, không lặp nhãn | PASS | ảnh 05 |
| Library: Tất cả, Album, Playlist | PASS | ảnh 03 |
| Playlist: tạo "TASK18A E2E", thêm 2 bài local, Playlist Detail, Phát tất cả | PASS | ảnh 06 |
| Smoke nhạc local: MediaSession `PLAYING(3)` "Hiraeth" | PASS | `logs/e2e-local-playback.txt` |
| Download Manager: mở được, hiện danh sách tác vụ "Đã tải" | PASS | ảnh 06 |
| Light theme: Home, Library, Player, Queue, Favorites, Nhạc đã tải, Lịch sử, Settings, Download Manager, Wrapped, Equalizer | PASS | ảnh 07 |
| Dark theme: Wrapped, Lyrics, Sleep Timer | PASS | ảnh 09 |
| Màn hình ngang: Search, Library, Favorites, Full Player | PASS (Player đã sửa) | ảnh 08 |

## NOT_TESTED
- Visualizer, Listening Stats, About, YouTube player, trang chi tiết Smart Playlist (Cá nhân hóa).
- Chọn nhiều bài sau khi đổi lề hàng bài hát (không chạy lại `Task16LibraryTest`; layout chọn không đổi).
- Trạng thái lỗi mạng/offline của Search (không giả lập mất mạng).
- Màn hình ngang của Queue, Home, Download Manager.
- Thiết bị thật, màn hình khác Pixel 4, cỡ chữ hệ thống lớn.
- Không chạy lại suite legacy, download matrix, long-run streaming (theo phạm vi task).

## Bảo toàn dữ liệu
- Room: so từng dòng với bản sao DB lúc baseline (`logs/room-before.json`, `logs/room-diff-final.json`). Kết quả **0 thiếu / 0 thừa** ở mọi bảng; `integrity ok`, `user_version 3`.
- Fixture do ảnh chụp và E2E tạo ra đã được xác định bằng diff, rồi dọn đúng phạm vi đó bằng một helper instrumentation tạm (đã xóa khỏi source):
  - 3 `listening_events`;
  - 1 dòng `listening_history` SoundCloud;
  - `playedAt` của media/136 và media/182, được trả về giá trị cũ;
  - 1 dòng metadata SoundCloud trong `local_tracks`.

  Playlist "TASK18A E2E" đã được xóa qua giao diện.
- Prefs: 20 file trùng từng byte với bản sao lưu (đã khôi phục `appearance.xml` về Dark, cùng `native_playback.xml`, `personalization.xml`, `search_history.xml`). File `library_filters.xml` do test tạo đã bị xóa.
- Cài đặt xoay màn hình của emulator đã được trả về như cũ (`accelerometer_rotation=1`, `user_rotation=0`).
- APK Demo trên máy: SHA-256 `c8fcd970…0492c`, khớp với file build.
