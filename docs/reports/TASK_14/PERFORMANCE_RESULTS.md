# Kết quả đo hiệu năng

Cùng Pixel_4, cùng profile Standard, cùng cấu hình YouTube, cùng từ khóa “Open Goldberg Bach”. Mỗi APK ở một tiến trình mới. Mỗi ca gồm gửi truy vấn đầu và gửi lại một lần. Thời gian HTTP do kết nối của app ghi. Đồng hồ giao diện tính từ thao tác ADB tới lần dump thấy trạng thái. Số UI gồm chi phí UiAutomator và có thể gồm hộp thoại đồng ý trong lần mở baseline đầu tiên. Dùng số HTTP để đối chiếu điều kiện tương đương hơn. Đây là một mẫu smoke.

| Chỉ số | Baseline | TASK 14 |
|---|---:|---:|
| `search.list` trong hai lần gửi | 1 | 1 |
| `videos.list` bổ sung metadata trong hai lần gửi | 1 | 1 |
| Cache hit/miss ở lần gửi đầu và gửi lặp | Lần lặp không gọi HTTP, chưa có counter riêng | 2 miss ở lần đầu, 2 hit ở lần lặp |
| HTTP search, lần đầu | 643 ms | 347 ms |
| HTTP metadata, lần đầu | 126 ms | 97 ms |
| Từ lúc gửi HTTP đầu đến parse, lần đầu | 774 ms | 472 ms |
| Phản hồi worker lần đầu, trừ debounce | Chưa có telemetry | 509 ms |
| Phản hồi worker cache nóng, trừ debounce | Chưa có telemetry | 63 ms |
| Cận trên UI lần đầu | 5688 ms | 3469 ms |
| Cận trên UI lần lặp | 2297 ms | 7108 ms |

Baseline đã có cache nên số lượt của ca truy vấn lặp giữ nguyên. Chênh lệch HTTP của một lượt không xác lập mức tăng tốc ổn định. Cận trên UI lần lặp tăng trong mẫu này, đồng hồ app và đồng hồ ADB đo hai đoạn khác nhau. [Baseline log](logs/before-youtube.log) · [Log sau sửa](logs/after-youtube.log)

Các ca bổ sung trên APK tối ưu ghi 493 ms cho trang hai với 19 mục duy nhất, 533 ms cho làm mới trang đầu và 13 ms cho cache nóng lúc offline. Hai ca offline không phát sinh Data API. Tổng phần benchmark và ca bổ sung là 4 lượt `search.list` và 4 lượt `videos.list` bổ sung metadata. Số này tách khỏi request Trang chủ theo vòng đời app. [Phân trang và offline](logs/live-pagination-offline.log)

SoundCloud hiện thiếu cấu hình live. Kiểm thử controlled đo số lần gọi transport giả và chạy TTL bằng đồng hồ giả, không suy ra độ trễ của Tavily hoặc SoundCloud. So mã baseline, đường enrich thử tối đa 3 mục đầu. TASK 14 thử tối đa 2 mục mỗi trang và tái sử dụng metadata đã đọc theo permalink, kể cả cache lỗi ngắn.

Mẫu controlled Standard ghi SoundCloud 11,11 ms để xử lý tập kết quả giả lần đầu và 0,28 ms lần cache nóng. Với hai WAV trong MediaStore, index local mất 26 ms ở cache miss và 0–1 ms ở cache hit theo độ phân giải telemetry. Baseline laptop chưa có bài cục bộ để so phép đo này trên cùng dữ liệu. [Telemetry Standard](logs/standard-controlled-metrics.log)
