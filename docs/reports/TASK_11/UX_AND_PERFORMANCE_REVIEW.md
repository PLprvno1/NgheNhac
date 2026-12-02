# UX and performance review

Quan sát build đang cài trên Pixel_4 emulator và đọc luồng source. Chỉ Home được mở lại như smoke ở task này; các đánh giá sâu playback dựa trên TASK10 live evidence.

- **Search → playback:** Search có nhiều nguồn, nhưng người dùng cần biết nguồn, khả năng phát, và lựa chọn local-first. Hãy phân biệt “không có kết quả”, “quota/network”, “không thể embed”.
- **Downloads:** Trạng thái resolver/source-specific có thể khó hiểu. Nút Download cần nói rõ khi không hỗ trợ; không để metadata success bị hiểu là file đã tải. Tránh URL locator trong UI/log.
- **Queue/source:** Native controls, IFrame và Widget có capability khác nhau. Disable/ẩn seek/next khi nguồn không hỗ trợ, đồng bộ nguồn đang active ở mini/full player.
- **Library:** File URI có thể mất sau xóa ngoài app. Cần empty state có hành động nhập/scan, báo file unavailable, reconcile mà không xóa record mù.
- **Lyrics/tools:** Manual lyrics và audio tools là chức năng thật nhưng cần thông báo khi thiết bị/nguồn không cấp audio session. Automatic lyrics không có nguồn tin cậy hiện được xác nhận.
- **Personalization:** Recommendation và Wrapped từ lịch sử cục bộ nên nêu mức dữ liệu tối thiểu; không gọi đó là AI hay recommendation toàn catalog.
- **Network/cache:** Debounce search, giữ cache metadata có TTL và pagination; không cache signed media URLs. Tavily/YouTube quota có thể cạn.
- **Tài nguyên:** Chaquopy+yt-dlp/ABI khiến Demo ~52.21MiB so Standard ~12.03MiB (TASK10 build metrics). Chỉ khởi tạo Python khi user vào luồng tương ứng; giữ Standard nhỏ.
- **Độ ổn định:** TASK10 instrumented 66 unit/profile + lint; live test còn trường hợp YouTube clock không tiến và device-only coverage còn thiếu. Cần ưu tiên deterministic recovery states hơn thêm hiệu ứng giao diện.

Chưa chạy toàn bộ screen reader, rotation, font scale, low-end physical devices hoặc benchmark PSS/CPU.
