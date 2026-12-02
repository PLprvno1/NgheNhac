# User flow audit
Ngày 01/12/2026.
- Home: thấy continue listening, Daily Mix 26 bài, history thật; bottom nav phản hồi.
- Search: mặc định SoundCloud, không thấy fixture chip trong điều hướng thường; history cũ xuất hiện. Chưa gọi tìm online mới.
- Library: playlist “Dem Sai Gon 06 Demo” 3 bài là dữ liệu đã tồn tại, không phải dữ liệu task12 tạo. Cards downloaded/favorite/history/Smart Playlist xuất hiện.
- Favorites: empty state hiện 0 bài cùng nút Library/Discover; chưa kiểm thử thêm/xóa favorite trong task12.
- Offline: kiểm thử ownership bằng ActivityScenario; sửa mini player sai nguồn và bỏ callback reload stale.
- Tools: instrumentation mở Lyrics/EQ/Visualizer/Stats/Personalization/Wrapped/Downloads/Offline, test focus/sleep/visualizer và lyrics offset cô lập. Không coi screen launch là toàn bộ feature PASS.
- End-to-end online search → play → favorite/playlist → download new → offline: NOT_TESTED ở task12. Chưa có bằng chứng mới để kết luận đã hoàn thiện.
- Fixture: SearchFragment chỉ tạo chip SoundCloud/YouTube/Local; developerFixture vẫn debug-only theo source. Không xóa developer test entry.
