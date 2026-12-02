# Thay đổi TASK 14

- `SearchViewModel`, `SearchFragment` và hai layout tìm kiếm xử lý debounce 220 ms cho lần gửi online, hủy khi sửa truy vấn hoặc đổi nguồn, giữ trang cũ khi tải lỗi và thêm nút Làm mới kết quả.
- `SearchText`, `LocalSearchIndex`, `MusicRepository`, `LocalMusicProvider` và truy vấn chỉ đọc của `LibraryDao` chuẩn hóa tiếng Việt, xếp tìm kiếm theo mức liên quan, tái sử dụng index ngắn và ưu tiên metadata Room. TrackKey và schema vẫn như baseline.
- `YouTubeSearch`, `YouTubeSession`, `YouTubeFailure`, `YouTubeMusicProvider` và `SearchRequest` giới hạn trường dữ liệu, làm mới có chủ đích, đánh dấu cache hit/miss/join và dùng cache hợp lệ khi offline.
- `SoundCloudSearchClient`, `SoundCloudEmbedClient`, `ExpiringLru` và `MusicApplication` phân trang tập kết quả Tavily đã tải, dùng cache metadata oEmbed theo permalink và xử lý hủy oEmbed.
- `Ui` gom lượt tải artwork cùng khóa, giới hạn tác vụ chờ và khóa callback theo lần bind. Thêm các ca kiểm thử JVM và instrumentation có fixture. Test TASK 10 và TASK 12 dùng tone độc lập, luồng TASK 12A nhấn đúng tựa và kiểm tra TrackKey thực sự đang phát.
- Giữ các profile Gradle, build dependency, API key, Room v3 và Media3 hiện có. Python 3.13.15 được bổ sung vào môi trường cục bộ qua uv cho Chaquopy, truyền đường dẫn qua tham số build.
