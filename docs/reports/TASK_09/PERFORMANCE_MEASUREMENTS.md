# Phép đo nhẹ trước/sau
Cùng Pixel_4 API37 x86_64, software GPU; Home Offline, không phát audio, không network discovery, thư viện gốc19 file đọc được. Đo sau trước khi thêm file chuyển đổi demo. Một cold launch/mỗi bản và hai swipe400ms; không stress. Đây là phép đo định hướng, không benchmark có ý nghĩa thống kê.

| Chỉ số | Trước | Sau |
|---|---:|---:|
| Cold am start -W TotalTime (ms) |2437|2535|
| Gọi Activity đang foreground (ms) |0|0|
| PSS (KB) |96647|97091|
| RSS (KB) |237124|246176|
| Frames trong mẫu cuộn |29|34|
| Janky frames (định nghĩa hiện tại) |18 (62.07%)|17 (50.00%)|
| Legacy janky |29 (100%)|31 (91.18%)|
| Frame p50 (ms) |38|38|
| Frame p90 (ms) |150|53|
| Frame p95 (ms) |150|57|
| Frame p99 (ms) |150|69|

Cold chậm thêm98ms; không kết luận tăng tốc. Số0 là gọi lại màn đang foreground, **không phải warm launch độc lập**. Launcher-return sau sửa WaitTime135ms là mẫu thêm, không có baseline tương ứng.

GPU p95 sau4950ms xuất hiện trên software rendering, không dùng suy luận tốc độ GPU điện thoại. Số frame, nội dung bố cục và scheduling Emulator khác nhau; không tuyên bố phần trăm cải thiện. Log meminfo/gfxinfo chọn lọc lưu trong logs/performance-*.log; không chứa database/media.
