# TASK 00 — Nguồn nhạc và Proof of Concept

**27/11/2026 · COMPLETED · CONDITIONAL GO**

YouTube là lựa chọn khả thi nhất cho video nhạc phổ biến ở ngân sách **0 đ**. Hai MV công khai đã phát và tạm dừng trong player chính thức trên Pixel 4. Tìm kiếm YouTube thật vẫn chờ API key hạn chế của dự án. WAV cục bộ đã phát hết khi tắt mạng. Giữ nhạc cục bộ làm luồng nghe offline và, ở TASK 01, luồng phát nền có MediaSession.

## 1. Công việc và môi trường

- Khảo sát chín nguồn bắt buộc, thêm iTunes Search API để đối chứng độ phủ. Xem thêm bốn API bổ trợ. Dùng bảng trọng số 100 và áp dụng điều kiện quyền truy cập, chi phí, tích hợp và xác thực.
- Rà bảy dự án GitHub, đối chiếu release, issue playback, GPL và các mẫu kiến trúc có thể học.
- Bổ sung PoC Java/XML vào project `com.example.nghenhac`. Môi trường Windows 11, AGP 9.3.3, Gradle 9.5.0, launcher JDK 17, daemon JDK 25, Android SDK 37, Pixel_4 API 37 và ADB 37.0.1. Dùng dependency sẵn có và Android platform APIs. Không đổi SDK, package, Gradle hoặc version catalog.

## 2. Kết quả thử nghiệm và PoC

| Phép thử | Kết quả |
|---|---|
| Build debug, lint và unit test sẵn có | **BUILD SUCCESS**, lint thành công, 1 test mẫu đạt |
| Cài/khởi chạy Pixel_4 | **EMULATOR VERIFIED** |
| Tìm kiếm Audius và iTunes storefront VN từ host | **SEARCH VERIFIED** trên 8 từ khóa, mỗi kết quả tối đa 5 mục |
| YouTube Data API | **BLOCKED**, thiếu key. HTTP 403 khi thử không key |
| Tìm fixture trong app | **MOCK ONLY**, hiển thị kết quả, giải mã dấu `&`, thử lại, báo ô rỗng và báo thiếu key |
| YouTube IFrame trong app | **PLAYBACK VERIFIED**, “Nơi Này Có Anh” và “Faded” có ready, playing, paused |
| WAV cục bộ qua SAF | **PLAYBACK VERIFIED**, tìm, phát, tạm dừng và phát hết khi không có mạng |
| Mất mạng lúc mở YouTube | **PASS**, báo timeout rồi tải lại thành công khi mạng trở lại |
| Audius media | **PASS HTTP media**, nhận HTTP 206 và header/audio signature. Android playback chưa thử |
| Jamendo | **BLOCKED**, ID đọc thử trả code 11 qua JSON |
| SoundCloud và Spotify | **PASS** endpoint oEmbed ở mẫu công khai. Playback chưa thử. Search REST bị giới hạn bởi đăng ký |

Ứng dụng có nút chọn nguồn, nhập từ khóa, báo trạng thái, thử lại, danh sách bài và nguồn. Nhánh YouTube Data API dùng search video nhạc nhúng được, nhận title, kênh và thumbnail, rồi mở IFrame trong Activity riêng. Key dành cho build debug. Có chính sách quyền riêng tư trong app và có thể tắt YouTube. Nút video công khai hoạt động độc lập với key. SAF chọn tệp để tìm theo tên và phát bằng MediaPlayer. [Kết quả kiểm tra và log](MUSIC_SOURCE_TEST_RESULTS.md)

## 3. Xếp hạng và lựa chọn

| Hạng | Nguồn | /100 | Vai trò |
|---:|---|---:|---|
| 1 | YouTube | 78.0 | Nguồn online chính có điều kiện, video foreground |
| 2 | Spotify | 60.0 | Embed/deep link hạn chế, Web API Development Mode cần Premium |
| 3 | iTunes Search API | 59.5 | Đối chứng catalog, preview thuộc mục đích quảng bá |
| 4 | Audius | 56.0 | Nguồn bổ sung cho indie có quyền phát |
| 5 | SoundCloud | 55.0 | Widget như tùy chọn theo URL, REST cần Artist Pro |
| 6 | Cục bộ Android | 53.0 | Dự phòng offline và luồng phát nền native ở TASK 01 |
| 7 | YouTube Music | 48.0 | Chưa có đường catalog công khai phù hợp |
| 8 | Jamendo | 47.5 | Có thể cân nhắc indie, credential thử bị chặn |
| 9 | Zing MP3 | 34.5 | Chưa đủ căn cứ cho tích hợp được cấp quyền |
| 10 | NhacCuaTui | 32.0 | Chưa đủ căn cứ cho tích hợp được cấp quyền |

Điểm mang tính quyết định thiết kế. Cột nào có dữ liệu thực nghiệm được đánh dấu trong [bảng điểm chi tiết](MUSIC_SOURCE_RESEARCH.md). Đề xuất YouTube làm nguồn online, SAF/MediaStore làm nguồn offline, Audius chỉ thêm nếu tuyển được nội dung indie phù hợp. SoundCloud Widget là tùy chọn theo liên kết đã xác định. Không dùng YouTube Music, Zing MP3 hay NCT qua thư viện lấy nội dung nội bộ. [Khảo sát mã nguồn mở](OPEN_SOURCE_REVIEW.md)

## 4. Chi phí, giới hạn và rủi ro

- **0 đ dự kiến và 0 đ phát sinh.** Gọi YouTube Data API trong quota mặc định, video công khai và tệp cục bộ. Không cần Premium cho luồng đề xuất, backend riêng, VPS hay domain. Audius Free là tùy chọn. SoundCloud REST và Spotify development mode nằm ngoài phương án 0 đ.
- 100 lượt search YouTube/ngày theo mặc định trên mỗi project. Bố trí tìm khi người dùng yêu cầu và theo dõi quota. Quyền phát phụ thuộc chủ nội dung, khu vực, phiên và WebView. Kết quả nhúng được khi tìm có thể thất bại khi mở. Không trích audio, phát nền hoặc tải video. [Quota](https://developers.google.com/youtube/data/guides/quota_and_compliance_audits) · [Chính sách YouTube](https://developers.google.com/youtube/terms/developer-policies)
- Nếu chấm điểm bắt buộc nghe **audio-only, phát nền hoặc khóa màn hình với hit online**, phương án YouTube là **NO-GO** cho yêu cầu đó. Hai luồng video online và audio cục bộ là phương án có thể làm ở ngân sách 0 đ.

## 5. File và thao tác của người dùng

| File hoặc nhóm | Vai trò |
|---|---|
| [MUSIC_SOURCE_RESEARCH.md](MUSIC_SOURCE_RESEARCH.md), [OPEN_SOURCE_REVIEW.md](OPEN_SOURCE_REVIEW.md) | Nguồn, điểm, tài liệu và giấy phép |
| [MUSIC_SOURCE_TEST_RESULTS.md](MUSIC_SOURCE_TEST_RESULTS.md), [ARCHITECTURE_PROPOSAL.md](ARCHITECTURE_PROPOSAL.md), [USER_ACTION_REQUIRED.md](USER_ACTION_REQUIRED.md) | Bằng chứng, kế hoạch kỹ thuật và thiết lập |
| [MainActivity.java](../../app/src/main/java/com/example/nghenhac/MainActivity.java), [YouTubeSearch.java](../../app/src/main/java/com/example/nghenhac/YouTubeSearch.java) | Màn hình tìm kiếm, adapter REST/fixture và luồng cục bộ |
| [YouTubePlayerActivity.java](../../app/src/main/java/com/example/nghenhac/YouTubePlayerActivity.java), [YouTubePrivacy.java](../../app/src/main/java/com/example/nghenhac/YouTubePrivacy.java) | IFrame, vòng đời foreground, điều khoản và quản lý sự đồng ý |
| [Layout tìm kiếm](../../app/src/main/res/layout/activity_main.xml), [layout player](../../app/src/main/res/layout/activity_youtube_player.xml), [strings](../../app/src/main/res/values/strings_poc.xml), [logo attribution](../../app/src/main/res/drawable-nodpi/youtube_logo.png) | Giao diện và tài nguyên. Logo lấy nguyên từ [YouTube Brand Resources](https://brand.youtube/youtube-logo) |
| [IFrame HTML](../../app/src/main/assets/youtube-player.html), [fixture](../../app/src/main/assets/youtube-fixture.json) | Player chính thức và JSON giả lập |
| [Manifest](../../app/src/main/AndroidManifest.xml), [Gradle app](../../app/build.gradle.kts), [.gitignore](../../.gitignore), [mẫu cấu hình](../../youtube.local.properties.example) | Quyền mạng, Activity, debug config và loại trừ key |

Một thao tác cần quyền chủ project Google Cloud là tạo API key hạn chế nếu muốn xác nhận tìm kiếm thật. Video mẫu, fixture và playback cục bộ chạy trực tiếp. [Các bước tạo và thử key](USER_ACTION_REQUIRED.md)

## 6. TASK 01 sau khi chốt

1. Xác nhận tiêu chí môn học chấp nhận trải nghiệm hai luồng và kiểm chứng YouTube Data API trên thiết bị tại Việt Nam.
2. Đưa adapter và controller vào kiến trúc đa nguồn. Tạo thư viện SAF/MediaStore, queue Media3 cho audio cục bộ và xử lý vòng đời, notification, khóa màn hình.
3. Dựng giao diện Java/XML/Material, BottomNavigationView, ba dạng menu, Intent và animation. Ưu tiên mini-player cục bộ, Palette và sleep timer.
4. Chỉ thêm provider indie hoặc lời đồng bộ sau khi qua kiểm chứng quyền và chất lượng mẫu.

TASK 01 chờ quyết định của người dùng.
