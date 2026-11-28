# Khảo sát mã nguồn mở

Kiểm tra **27/11/2026**. Đối chiếu README, cây mã nhánh mặc định, metadata GitHub, release và issue công khai. Ngày push/release dưới đây lấy theo UTC. Issue ghi nhận triệu chứng của upstream, không xác nhận lỗi còn xảy ra với mọi phiên bản.

| Dự án | Nhánh, ngày push và release mới nhất từ API GitHub | Bảo trì và tình trạng phát | Giấy phép GitHub |
|---|---|---|---|
| Metrolist | `main`, 27/11/2026. [v14.0.1, 19/11/2026](https://github.com/MetrolistGroup/Metrolist/releases/tag/v14.0.1) | Push gần ngày khảo sát. [#5411 dừng phát nền trên HONOR, mở](https://github.com/MetrolistGroup/Metrolist/issues/5411) | GPL-3.0 |
| SimpMusic | `dev`, 27/11/2026. [v2.6.0, 14/11/2026](https://github.com/maxrave-dev/SimpMusic/releases/tag/v2.6.0) | Push gần ngày khảo sát. [#2811 crash khi phát từ Home trên Android Auto, đóng](https://github.com/maxrave-dev/SimpMusic/issues/2811) | GPL-3.0 |
| OuterTune | `lite`, 12/10/2026. [v0.10.1, 19/12/2025](https://github.com/OuterTune/OuterTune/releases/tag/v0.10.1) | Có thay đổi trong 2026, bản release gần nhất đã cũ hơn. [#1295 Playback Error, mở](https://github.com/OuterTune/OuterTune/issues/1295) · [#735 tổng hợp HTTP 403 và tải vô hạn, đóng](https://github.com/OuterTune/OuterTune/issues/735) | GPL-3.0 |
| InnerTune | `dev`, 13/11/2025. [v0.5.10, 01/09/2024](https://github.com/z-huang/InnerTune/releases/tag/v0.5.10) | Repo chưa archive, lần push đã hơn một năm. [#1813 bài không phát được, mở](https://github.com/z-huang/InnerTune/issues/1813) | GPL-3.0 |
| NewPipe | `dev`, 25/11/2026. [v0.29.3, 10/11/2026](https://github.com/TeamNewPipe/NewPipe/releases/tag/v0.29.3) | Có bảo trì gần ngày khảo sát. [#12378 khôi phục sai vị trí khi đổi Android user, mở](https://github.com/TeamNewPipe/NewPipe/issues/12378) | GPL-3.0 |
| NewPipe Extractor | `dev`, 23/11/2026. [v0.27.1, 10/11/2026](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.1) | Có bảo trì gần ngày khảo sát. [#858 xử lý dữ liệu HLS/DASH/progressive, mở](https://github.com/TeamNewPipe/NewPipeExtractor/issues/858) · [#1392 lỗi playback phụ thuộc cơ chế nền tảng, mở](https://github.com/TeamNewPipe/NewPipeExtractor/issues/1392) | GPL-3.0 |
| Navidrome | `master`, 27/11/2026. [v0.64.2, 24/09/2026](https://github.com/navidrome/navidrome/releases/tag/v0.64.2) | Push gần ngày khảo sát. [#5257 web client thỉnh thoảng ngừng phát, mở](https://github.com/navidrome/navidrome/issues/5257) | GPL-3.0 |

## Kiến trúc và phần có thể học

### Metrolist

Kotlin đa nền tảng, có `androidApp`, `desktopApp` và `shared`. Android dùng Compose, lớp search ViewModel riêng và layer chia sẻ cho nghiệp vụ. Metadata chuẩn hóa cùng lớp DB dùng Room, có schema version. `MusicService` và `PlayerConnection` tách service/consumer, `AndroidQueueCoordinator` cùng policy chuyển bài và khôi phục vị trí quản lý queue. `LyricsRepository` điều phối nhiều provider và ứng dụng có dịch/romanization. Học cách phân quyền sở hữu queue cho controller, snapshot phục hồi và thay đổi giao diện player theo sở thích. Tự triển khai ý tưởng, tránh phụ thuộc module lấy nội dung YouTube nội bộ. [Android playback](https://github.com/MetrolistGroup/Metrolist/tree/main/androidApp/src/main/kotlin/com/metrolist/android/playback) · [Shared code](https://github.com/MetrolistGroup/Metrolist/tree/main/shared/src/commonMain/kotlin/com/metrolist/shared)

### SimpMusic

Kotlin và Compose Multiplatform cho Android/desktop. Lớp giao diện chung có `SearchViewModel`, các navigation graph và destination cho Search, Library, Player và Lyrics. Kết quả tìm kiếm lấy từ YouTube/YouTube Music và ánh xạ thành dữ liệu màn hình. README mô tả cache offline, đồng bộ thư viện, nhiều nguồn lyric (SimpMusic Lyrics, LRCLIB…), nhập lyric thủ công, bù offset và hiệu ứng theo nhịp. Các lớp Android cập nhật dữ liệu nền qua worker. Tham khảo điều hướng player, hiệu chỉnh offset, phủ lyric theo thời gian và cách tách trạng thái hiển thị queue. Giới hạn phần đã khảo sát chưa đủ để quy kết implementation chi tiết của service, queue và persistence chỉ từ cây GUI. Học pattern, giữ triển khai độc lập và tra tài liệu của từng dịch vụ lyric. [README](https://github.com/maxrave-dev/SimpMusic/tree/dev) · [Giao diện chung/điều hướng](https://github.com/maxrave-dev/SimpMusic/tree/dev/composeApp/src/commonMain/kotlin/com/maxrave/simpmusic/ui)

### OuterTune

Android Kotlin/Compose, phát bằng Media3. Có màn search local/online, cơ chế quét tệp, `MediaMetadata` để đưa dữ liệu vào player. `MusicService` và `PlayerConnection` nối player với UI. `QueueBoard`, `QueueDao`, `QueueEntity` và bảng liên kết cho phép lưu nhiều queue trong Room. `LyricsHelper` và provider cục bộ hỗ trợ lời đồng bộ, README nêu LRC/TTML. Có thể tự viết queue cục bộ dựa trên mẫu phân quyền sở hữu và kiểm thử khôi phục, hoặc hiện thực đọc sidecar dựa vào đặc tả định dạng. Các lỗi 403 minh họa chi phí duy trì luồng không chính thức. [Android app](https://github.com/OuterTune/OuterTune/tree/lite/app/src/main/java/com/dd3boh/outertune)

### InnerTune

Kotlin/Compose. Hai nhánh search local/online, online dùng module cộng đồng `innertube` để lấy trang kết quả. `MediaMetadata` ánh xạ bài và album; Room có `MusicDatabase`, DAO và entity lyric. `MusicService`/Media3, `PlayerConnection`, các kiểu queue và `PersistQueue` làm mẫu cho khôi phục tiến trình. Lyrics gồm LRCLIB và provider khác. Có thể học mô hình metadata optional, phân tách UI/service và logic xử lý timestamp. Vòng đời repo và lỗi phát là lý do tránh dùng làm nền hoặc dependency. [Android app](https://github.com/z-huang/InnerTune/tree/dev/app/src/main/java/com/zionhuang/music) · [Module cộng đồng](https://github.com/z-huang/InnerTune/tree/dev/innertube)

### NewPipe

Android Java/Kotlin và XML/Fragments. `SearchFragment` gọi layer extractor và chuyển kết quả đa loại sang danh sách; metadata `InfoItem`/stream được ánh xạ cho UI. `PlayerService`, lớp `Player` và các kiểu play queue quản lý chuyển bài/sự kiện. Room lưu lịch sử tìm kiếm/phát, subscription, playlist local/remote và trạng thái stream. Có subtitle cho video theo khả năng extractor; cây khảo sát không cho thấy layer lyric nhạc đồng bộ độc lập. Tham khảo cấu trúc View/Fragment, cập nhật queue theo sự kiện và migration DB. Không dùng bộ lấy luồng làm cơ sở phát YouTube cho bài này. [Android app](https://github.com/TeamNewPipe/NewPipe/tree/dev/app/src/main/java/org/schabi/newpipe)

### NewPipe Extractor

Thư viện Java/Kotlin phân adapter theo `StreamingService`, có `SearchExtractor`, model kết quả, paging, thumbnail/uploader và mô tả stream. Có YouTube, SoundCloud, PeerTube, Bandcamp và media.ccc trong cây mã, với implementation khác nhau theo dịch vụ. Playback service, queue, Room, lyrics UI và màn hình thuộc ứng dụng host. Bài học phù hợp là adapter độc lập, capability từng provider, metadata chuẩn hóa và không giả định search chỉ trả track. Giấy phép GPL cho thư viện không cấp quyền với catalog bên thứ ba. [Extractor source](https://github.com/TeamNewPipe/NewPipeExtractor/tree/dev/extractor/src/main)

### Navidrome

Backend Go chạy trên thư viện tệp của người dùng, UI web React, persistence SQLite và scanner đọc tag. Có search full-text, metadata và cover theo thư viện, endpoint Subsonic/OpenSubsonic để tìm và stream, transcoding qua FFmpeg khi được cấu hình. `core/playback/queue.go` và repository lưu queue/vị trí server. Server phục vụ stream, Android client vẫn sở hữu playback service. Lyrics hỗ trợ tag/sidecar và nhiều định dạng, có endpoint tương thích. Tham khảo scanner, ID bền, queue và playlist chia sẻ. Có thể cài server hợp pháp cho tệp có quyền và viết client Java độc lập từ đặc tả OpenSubsonic. Không cần dựng server ở PoC. [Mã nguồn](https://github.com/navidrome/navidrome) · [Tương thích Subsonic](https://www.navidrome.org/docs/developers/subsonic-api/) · [Đặc tả OpenSubsonic](https://opensubsonic.github.io/docs/endpoints/)

## Cách tái sử dụng

1. Học cách tổ chức queue, search, metadata, Room migration và UI, rồi viết lại Java/XML bằng AndroidX/Material. Với module nhỏ như parser LRC, tự triển khai từ đặc tả hoặc chọn thư viện sau khi đọc giấy phép cụ thể.
2. Nếu phân phối mã GPL hoặc bản dẫn xuất, xác định nghĩa vụ GPL (thông báo bản quyền, giấy phép, mã nguồn tương ứng và điều kiện phân phối) cùng giấy phép dependency trước khi tích hợp. TASK 00 viết mã riêng, không nhúng code của bảy dự án. [GPL v3](https://www.gnu.org/licenses/gpl-3.0.html)
3. Tách quyền sử dụng source code khỏi quyền truy cập API, âm thanh, hình ảnh và lyric. Dùng hợp đồng công khai của provider, IFrame chính thức hoặc tệp được cấp quyền. [YouTube API Developer Policies](https://developers.google.com/youtube/terms/developer-policies)
