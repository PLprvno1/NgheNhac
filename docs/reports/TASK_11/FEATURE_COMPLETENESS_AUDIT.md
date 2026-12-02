# Feature completeness audit

Phân loại dựa trên source, TASK10/09 reports và smoke test; không coi XML/class đơn thuần là bằng chứng hoàn chỉnh.

| Khu vực | Kết quả | Giới hạn/evidence |
|---|---|---|
| Home/navigation | Có thật; Main mở trên Pixel_4 | Smoke launch đạt; chưa đi từng card/action toàn bộ |
| Search YouTube | Tích hợp Data API, loading/error/paging | API/quota phụ thuộc key/network; cần test quota/error UI |
| SoundCloud discovery/search | Tavily bridge/public URL + widget | Kết quả discovery không đồng nghĩa playable; quota/plan chưa xác minh |
| Online playback | IFrame YouTube và SoundCloud Widget có smoke live ở TASK10 | Một YouTube video không tiến content clock; TASK10 ghi 10 PARTIAL tổng |
| Native/offline playback | Media3 local, queue, notification/background | TASK10 kiểm thử queue/screen-off; Bluetooth/hardware và reboot chưa nghiệm thu |
| Mini/full player/queue | Native controls, seek/reorder/shuffle/repeat; source gate TASK10 | Khác biệt capability theo source; phải giải thích lệnh unavailable |
| Library/favorites/playlists/history | Room entities/use cases thực tế | TASK10 Room giữ PK; UX empty/error/deleted file cần kiểm thử thao tác đầy đủ |
| Downloads/converter | Download manager, resolver, MediaCodec/LAME, MediaStore | Capability source-specific; TASK09 reports nói rõ giới hạn live YouTube/SoundCloud. Demo resolver flag riêng; không mô tả như production universal downloader |
| Lyrics | Lyrics editor/synced playback | Automatic lyrics tạm hoãn; provenance/empty state cần làm rõ |
| EQ/visualizer/sleep/statistics | Audio effect + signal/timer/stat screens | TASK10 test có smoke/controlled checks, không có handset hardware acceptance |
| Recommendation/Smart Mix/Wrapped | RecommendationEngine/personalization local data | Không có collaborative/cloud intelligence; explain seed data/history threshold |
| Settings/appearance | Theme/system setting, download/privacy settings | API keys và build variants phải dễ hiểu; không lộ key. APK demo lớn do Python |
| Placeholder/fixture | SearchViewModel FIXTURE và debug developerFixture tồn tại | Fixture là test-only, cần tránh xuất hiện trong production navigation |
| Performance | artwork downsampling, network calls async, Media3 single owner | Không có benchmark nhiều giờ/memory; APK size TASK10 measured, no stress profile |

Acceptance status nên lấy từ report TASK10 matrix, không suy diễn tất cả PASS từ smoke mở Home.
