# Feature opportunities

| Ưu tiên | Cơ hội | Giá trị/tái sử dụng | Khả thi, cost, complexity | Regression risk |
|---|---|---|---|---|
| P0 | Hoàn thiện action flows và trạng thái lỗi/empty | Dùng ViewModel/Room/API hiện có; giảm dead ends | Cao, 0 phí API mới, M | Cao ở điều hướng và state |
| P0 | Download capability honesty + file reconciliation | DownloadRepository, MediaStore, Room hiện có | Cao; không mở rộng quyền nguồn; M | Cao, dữ liệu/files |
| P1 | Cache/search pagination/duplicate suppression | YouTube search, Tavily, SoundCloud links | Cao; tiết kiệm quota/latency; M | Trung bình relevance/stale data |
| P1 | Enrich metadata/artwork cho local tracks | MediaStore tags + YouTube/SoundCloud metadata có sẵn | Vừa; không tự ghép track sai; M | Trung bình metadata overwrite |
| P1 | Playlist/library bulk actions và “play next” xuyên nguồn | Queue/Room/MusicTrack hiện tại | Cao, miễn phí; M | Cao queue semantics |
| P2 | Smart Mix transparency | Listening history/favorites/local recommendation | Vừa; không thêm API, S | Bias/cold start; cần giải thích |
| P2 | Android MediaLibraryService/Auto/cast | Media3 session architecture | Khả thi nhưng user value chưa chứng minh; L | Permission/device compatibility |
| Deferred | Automatic lyrics | Không có nguồn license/reliable đã xác nhận | Trì hoãn theo yêu cầu | Copyright/source stability |
| Drop/defer | Mở rộng scraping/downloader universal | Không phù hợp giới hạn chính thức/độ bền | Không đề xuất | Rủi ro cao |

Thứ tự: correctness và sự rõ ràng trước tính năng mới; không cần dịch vụ trả phí.
