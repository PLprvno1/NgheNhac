# Kết quả kiểm thử TASK 14

Ngày 02/12/2026, Pixel_4 API 37. Ca live dùng API thật. Ca controlled dùng đồng hồ/transport fake hoặc tone WAV tự tạo. Các test offline tạm tắt Wi-Fi và dữ liệu emulator rồi phục hồi trạng thái.

| Ca | Loại | Kết quả | Bằng chứng |
|---|---|---|---|
| YouTube truy vấn mới và truy vấn lặp | Live | PASS | 10 kết quả. Một `search.list` và một `videos.list` cho hai lần gửi trên mỗi bản. |
| YouTube phân trang, dedup, làm mới | Live | PASS | Trang 1 có 10 mục, trang 2 ghép thành 19 mục. Làm mới đọc trang 1 và hiện 10 mục. |
| YouTube offline | Emulator | PASS | Truy vấn cache hiện kết quả, cache miss hiện lỗi và Thử lại. Hai ca không gọi endpoint. |
| SoundCloud Search | Live | BLOCKED | UI báo thiếu cấu hình Tavily của laptop. Không gửi request Tavily có tính quota. |
| Timeout, quota và HTTP 429 | Controlled | PASS | JVM kiểm tra phân biệt mã 429/quota/timeout ở Tavily và YouTube. Timeout giả của lần làm mới không làm mất cache YouTube còn hạn. |
| SoundCloud phân trang, cache, expiry, refresh, oEmbed | Controlled | PASS | 13 permalink duy nhất theo hai trang 8 + 5. Cache nóng chỉ dùng 1 lần gọi index ban đầu và 2 oEmbed. Làm mới và quá hạn tạo lượt tải index theo chính sách. |
| Cache YouTube và hủy tìm kiếm | Controlled | PASS | Phân biệt key loại/trang, refresh, expiry và clear. Đổi chữ hoặc nguồn trong debounce hủy lần gửi cũ. |
| Tìm nhạc thiết bị và artwork | Emulator với WAV tự tạo | PASS | Tiếng Việt có dấu, không dấu và nhiều khoảng trắng đều tìm 2 bản thu. Ca rebind có latch cho callback cũ, xác nhận chỉ callback hiện hành tới ImageView và ảnh thiếu dùng placeholder. |
| Search → playback → favorite → playlist | Emulator với WAV tự tạo | PASS | Kiểm TrackKey đang phát, favorite, tạo/đổi tên playlist, reorder, mở lại và dọn dữ liệu test. |
| Hồi quy TASK 10, 12, 12A, 13 trong phạm vi | Controlled | PASS | Snapshot corrupt/missing, ownership mini-player, vòng đời offline, structural integrity và cleanup journal. |

## Kết quả và lần chạy lại

Lượt Demo đầu phát hiện lần mở lại trang SoundCloud vẫn gọi hai oEmbed cho hai vị trí kế tiếp, và test snapshot TASK 10 cần file tải từ máy cũ. Đã cố định phạm vi enrich vào hai vị trí đầu mỗi trang và đổi test snapshot sang tone tổng hợp độc lập. Lượt Standard đầu còn chờ playback sau matcher chọn hàng tổng quát và chờ queue native từ ca trước. Harness sau đó nhấn đúng tựa, kiểm tra TrackKey đang phát và tạo queue riêng cho ca ownership. Lượt Standard chạy lại đạt 10/10. [Lượt Demo đầu](logs/demo-first-instrumentation.log) · [Lượt Standard đầu](logs/standard-first-instrumentation.log) · [Standard chạy lại](logs/standard-instrumentation.log)

Ở lượt tổng hợp Demo kế tiếp, 9/10 ca đạt. Ca E2E dừng khi hộp chọn playlist vẫn mở sau thao tác chạm nút Tạo playlist. Harness chờ animation của bottom sheet rồi kích hoạt nút đang hiển thị. Lượt chạy riêng đạt 1/1 trên cùng APK ứng dụng. [Demo 9/10](logs/demo-pre-harness-instrumentation.log) · [E2E chạy riêng](logs/demo-e2e-recheck.log)

| Profile | Build APK | Unit test | Lint | Instrumentation trên Pixel_4 |
|---|---|---|---|---|
| Standard | PASS | PASS · 68/68 | PASS · 0 lỗi, 11 cảnh báo | PASS · 10/10 |
| Demo | PASS | PASS · 68/68 | PASS · 0 lỗi, 11 cảnh báo | PASS · 10/10 sau khi đồng bộ thao tác tạo playlist |

[Build Standard](logs/standard-handoff-build.log) · [Build Demo](logs/demo-final-build.log) · [Instrumentation Demo](logs/demo-instrumentation.log) · [Unit, lint, SHA-256 và AVD](logs/handoff.json)

Room v3 giữ nguyên schema và dữ liệu bootstrap khi cập nhật APK. Kiểm tra `integrity_check` trả về `ok`. Số dòng nghiệp vụ trước và sau là 0 vì bộ fixture kiểm thử đã được dọn. APK cài trên Pixel_4 khớp SHA-256 bản Demo và Activity khởi động thành công. [Room trước](logs/room-before.json) · [Room sau](logs/room-after.json) · [Khởi động Demo](logs/final-launch.log)

## Ảnh emulator

- [YouTube baseline](screenshots/before-youtube.png) · [YouTube sau tối ưu](screenshots/after-youtube.png) · [Trang hai](screenshots/youtube-page2.png) · [Làm mới](screenshots/youtube-refresh.png)
- [Cache offline](screenshots/youtube-offline-cache.png) · [Lỗi offline và Retry](screenshots/youtube-offline-retry.png) · [SoundCloud thiếu cấu hình](screenshots/soundcloud-missing-local-config.png)
- [Local không dấu](screenshots/demo-14-local.png) · [Phát từ Search](screenshots/demo-01-search-playing.png) · [Playlist thử nghiệm](screenshots/demo-02-playlist.png) · [Mở lại playlist](screenshots/demo-03-playlist-reopened.png)
- [Demo tại bàn giao](screenshots/demo-handoff.png)
