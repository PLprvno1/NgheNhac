# Kết quả kiểm thử – TASK 15 FINAL

Pixel_4 (`emulator-5554`, Android 17). Live = mạng thật; controlled = fixture riêng. Không có thiết bị thật.

## Build (một lượt cuối mỗi profile)

| Profile | assemble | Unit | Lint |
|---|---|---|---|
| Demo | PASS | **88/88** | **0 lỗi / 11 cảnh báo** |
| Standard | PASS | **88/88** | **0 lỗi / 11 cảnh báo** |

## Instrumentation Demo (`logs/instrument-demo.txt`) – 10/10 PASS

| Ca | Kết quả | Ghi chú |
|---|---|---|
| Task15FinalTest a: history SoundCloud live | PASS | 1 phiên, `listenedMs=30.649` (phát thật ~32 s; 12 s pause và seek không tính), qualified, metadata `Sentinel (CC-BY) / Scott Buckley`; xuất hiện trong history, mix Popular và dữ liệu Wrapped; `library` thiết bị không có SoundCloud |
| Task15FinalTest b: MixedQueue Demo | PASS | 1 item stream native; offline → không có item, báo `offline` |
| Task15FinalTest c: dọn metadata mồ côi (controlled) | PASS | |
| Task15B2 Favorites dedup và mở lại | PASS | regression Favorites |
| Task15B3 Playlist mở lại / Favorite giữ metadata | PASS | regression Playlist |
| Task15B3 offline giữ bản tải / Standard dùng Widget | PASS | local-first |
| Task15 stream: full track, seek, Next | PASS | regression phát native |
| Task15 snapshot không có URL ký | PASS | |
| Task15B1 làm giàu metadata, đổi nguồn nhanh | PASS | |
| Task15A catalog tải đã xác minh | PASS | |

Trên **APK bàn giao** `9e5221c7…`: Task15FinalTest **3/3 PASS** (`logs/instrument-demo-final-apk.txt`, `listenedMs=30.614`).

## Instrumentation Standard (`logs/instrument-standard.txt`) – 4/4 PASS
Task15FinalTest b (bài SoundCloud online **không** vào native queue: `items=0 widgetOnly=true`), Task15FinalTest c, Task15B2 Favorites, Task15B3 offline/Widget.

## E2E live (Demo)
`logs/e2e-screen-off.jsonl`, `logs/e2e-listening-events.txt`, ảnh 01–04.

| Bước | Kết quả |
|---|---|
| Search SoundCloud → phát Convergence (01) | PASS |
| Home + tắt màn hình 45 s: vị trí 3,5 → 19,1 → 36,1 → 49,4 s | PASS |
| Lịch sử nghe: "Convergence (CC-BY) · Scott Buckley · SoundCloud · Đã nghe 00:52" (02); Room `listenedMs=52.960` | PASS |
| Smart Playlist → Daily Mix trộn local + SoundCloud (03) | PASS |
| Phát lại "Hiraeth (CC-BY)" từ Daily Mix → MixedQueue phát bản tải (local-first, 0 lần resolve stream) | PASS |
| Wrapped: "4. Convergence (CC-BY) · 1 lượt · 00:52" (04) | PASS |
| Smoke local: Chopin phát 38,9 s, event LOCAL `listenedMs=40.035` | PASS |
| Standard: Lịch sử → bài SoundCloud chưa tải → Widget `SoundCloudPlayerActivity` (05) | PASS |

## Không chạy lại (theo phạm vi task)
Long-run 15 phút, toàn bộ suite 109 test, ma trận tải TASK 15A, UI navigation TASK 15A/15B. Lỗi baseline legacy giữ nguyên như TASK 15A (fixture máy cũ, process-kill, Python 3.13/3.12, một test Espresso focus lỗi ngẫu nhiên).

**NOT_TESTED:** thiết bị thật, Bluetooth, thiếu dung lượng.

## Bảo toàn dữ liệu
- Room trước (23:17:15) và sau: `download_tasks 7, favorites 0, listening_events 98, listening_history 16, local_tracks 16, saved_links 1`, `integrity_check=ok`, **trùng hoàn toàn**.
- 8 listening event do test và E2E tạo đã được xóa qua `removeHistory`, cách này tự dọn metadata SoundCloud mồ côi (`logs/cleanup.txt`).
- `native_playback.xml` và `personalization.xml` được khôi phục, trùng từng byte bản sao lưu.
