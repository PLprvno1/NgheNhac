# Kết quả kiểm chứng nguồn nhạc

Thực hiện **27/11/2026**, giờ Việt Nam. `PASS` đạt phép thử ghi rõ ở từng dòng. `FAIL` là phép thử chạy nhưng sai kết quả mong đợi. `BLOCKED` thiếu điều kiện để xác nhận, chẳng hạn credential hoặc đường tích hợp. `NOT_TESTED` là chưa thực hiện. `MOCK ONLY` áp dụng cho dữ liệu fixture.

## Môi trường

| Thành phần | Kết quả kiểm tra |
|---|---|
| Workspace | D:\Android\NgheNhac, có project Java/XML, package `com.example.nghenhac`, branch Git `main`; có thay đổi đã stage trước TASK 00. Git 2.55.0.windows.3. |
| Toolchain | Windows 11 x64, Gradle wrapper 9.5.0, AGP 9.3.3. Launcher Temurin 17.0.20.1, Gradle daemon dùng JDK 25 đã có, source/target Java 11. |
| SDK | Platforms 34, 35, 36, 37.0; build tools 33.0.1, 35.0.0, 36.0.0. Cấu hình dự án min 24, compile/target 37. |
| Dependency nền | AndroidX Activity 1.13.0, AppCompat 1.8.0, ConstraintLayout 2.2.2, Material 1.14.0, JUnit 4.13.2 và Espresso 3.7.0 theo version catalog. |
| Android | Pixel_4, emulator-5554, API 37, x86_64, image Google Play 16 KB. ADB 37.0.1, WebView 149.0.7827.5. |
| Internet | GitHub API HTTP 200, Google Developers có truy cập, iTunes HTTP 200, YouTube Data API trả 403 khi thiếu key. Host và emulator đều thử được Internet. IP thị trường thực tế chưa xác nhận. |

## Từ khóa

| Nhóm | Bộ đầy đủ |
|---|---|
| A · Nghệ sĩ Việt Nam | **Sơn Tùng M-TP**, **HIEUTHUHAI**, Đen, MONO, tlinh, Mỹ Tâm, Vũ, Bích Phương, Hoàng Thùy Linh, ERIK |
| B · Nghệ sĩ quốc tế | **Taylor Swift**, The Weeknd, **Alan Walker**, Ed Sheeran, Bruno Mars, Billie Eilish, Ariana Grande, BLACKPINK, BTS, Justin Bieber |
| C · Tên bài | Chúng Ta Của Hiện Tại, **Nơi Này Có Anh**, Bật Tình Yêu Lên, Ngày Mai Em Đi, Có Chắc Yêu Là Đây, **Faded**, Blinding Lights, Shape of You, Believer, Perfect |
| D · Thể loại/chủ đề | **V-pop**, K-pop, US-UK, EDM, **Lo-fi**, Chill, Acoustic, Remix Việt Nam, Nhạc học tập, Nhạc thư giãn |

**In đậm** là tám từ khóa đối chứng cho ba endpoint đọc. Gửi lần lượt 1 request/từ khóa/nguồn, lấy 5 mục đầu (`limit=5`). iTunes dùng storefront VN, giãn request ít nhất 3,1 giây. Khoảng thời gian là từ lúc bắt đầu request đến khi nhận header, đo trên host, gồm DNS/kết nối và chuyển hướng nếu có. Kết quả gắn với mẫu và ngày kiểm tra. Đánh dấu liên quan dựa trên title/artist/uploader, phân biệt “bản đúng” và “tên đúng nhưng người đăng khác”. Chỉ thử media đại diện qua cơ chế công bố.

## Search và metadata

| Từ khóa | Audius, top 5 | iTunes Store VN, top 5 |
|---|---|---|
| Sơn Tùng M-TP | 5 kết quả nhắc đến nghệ sĩ hoặc bài liên quan; có “Hơi Ảo Edit”, “High Pitched” và tài khoản khác. 0 bản xác minh chính thức. | 5 bài ghi đúng nghệ sĩ, gồm bản solo và hợp tác. |
| HIEUTHUHAI | 5 mục có tên nghệ sĩ trong title, uploader là Nolan Lee hoặc leonhard_3007. 0 bản xác minh chính thức. | 5 bài ghi đúng nghệ sĩ hoặc hợp tác, có “Không Thể Say”. |
| Taylor Swift | 5 có tên nghệ sĩ trong title, có “Opalite … Pop Mix”, bootleg và các uploader khác. 0 bản xác minh chính thức. | 5 bài của Taylor Swift, có “Cruel Summer” và “Blank Space”. |
| Alan Walker | 5 có tên hoặc phong cách nghệ sĩ trong title. Có instrumental, remix và mục khác uploader. 0 bản xác minh chính thức. | 5 bài ghi Alan Walker, 1 bài hợp tác. |
| Nơi Này Có Anh | 1 mashup liên quan (Khoa), 4 mục lệch. | 2 mục cùng tên + cùng nghệ sĩ, 1 remix cùng nghệ sĩ, 2 phiên bản khác nghệ sĩ. |
| Faded | 1 instrumental gắn Alan Walker, 4 tiêu đề trùng/gần trùng từ nghệ sĩ khác. | 2 mục cùng tên + cùng nghệ sĩ, 1 piano version Alan Walker, 1 remix và 1 bài trùng tên của ZHU. |
| V-pop | Từ khóa trả về pop quốc tế/K-pop, 0 mục rõ là V-pop trong 5 đầu. | 4 mục có nghệ sĩ Việt, 1 mục K-pop. Từ khóa chung chưa chứng minh hệ thống genre. |
| Lo-fi | 5 mục có dấu hiệu Lo-fi theo title, thích hợp cho đối chứng indie. | 5 kết quả theo title, gồm âm thanh học tập và bài tên LO-FI. |

- **Audius SEARCH VERIFIED.** 8/8 HTTP 200, khoảng 360–844 ms. 40 mục có title/uploader, 38/40 có đối tượng artwork và 38/40 đánh dấu streamable. Hai mục có cờ downloadable, cờ này chưa đủ để kết luận quyền sử dụng. Trường artwork là metadata và chưa đo lỗi ảnh riêng. [Endpoint](https://docs.audius.co/api/)
- **iTunes SEARCH VERIFIED.** 8/8 HTTP 200, khoảng 406–547 ms. 40/40 mục có title/artist, URL artwork và URL preview. Preview được đánh dấu từ JSON, chưa kiểm tra media theo mục đích quảng bá. [API và quyền](https://performance-partners.apple.com/search-api)
- **Jamendo BLOCKED.** 8/8 HTTP 200, 422–797 ms, nhưng JSON trả `headers.code=11` (application suspended theo tài liệu) qua ID thử đọc công bố. Không dùng danh sách rỗng này để suy luận kho nhạc. [Auth](https://developer.jamendo.com/v3.0/authentication) · [Mã phản hồi](https://developer.jamendo.com/v3.0/response-codes)
- **YouTube Data API BLOCKED.** Request thiếu key cho `Faded` trả HTTP 403, `PERMISSION_DENIED`, 141 ms. Đã đối chiếu kết quả công khai từ kênh chính thức cho bốn nghệ sĩ trong tập mẫu, theo liên kết dưới đây. Việc đối chiếu không đo thứ hạng, coverage của `search.list` hoặc quota thật. [Sơn Tùng M-TP](https://www.youtube.com/watch?v=FN7ALfpGxiI) · [HIEUTHUHAI](https://www.youtube.com/watch?v=i0nd3NPJ4MI) · [Taylor Swift](https://www.youtube.com/watch?v=b1kbLwvqugk) · [Alan Walker](https://www.youtube.com/watch?v=60ItHLz5WEA)
- **SoundCloud REST BLOCKED** do chưa có app credential (Artist Pro), **Widget metadata PASS** qua oEmbed ở URL chính thức `alanwalker/faded-1`, HTTP 200, 532 ms, title “Faded by Alan Walker”, author Alan Walker, có HTML. Đường `/faded` đo lần đầu 404. Metadata thành công chưa xác nhận full/preview. [Trang bài](https://soundcloud.com/alanwalker/faded-1) · [Widget API](https://developers.soundcloud.com/docs/api/html5-widget)
- **Spotify Web API BLOCKED** do Development Mode cần credential Premium. Request Spotify oEmbed bằng curl Windows trả HTTP 200 cho ID công khai, Python gặp lỗi TLS trust và không bỏ qua TLS. Chưa kiểm thử app Remote, phiên đăng nhập, phát full hay preview. [Quota](https://developer.spotify.com/documentation/web-api/concepts/quota-modes) · [Embeds](https://developer.spotify.com/documentation/embeds)
- **YouTube Music, Zing MP3, NhacCuaTui NOT_TESTED** cho tìm/phát trong Android. Chưa xác định được đường API catalog được cấp phép theo điều kiện dự án. Không dùng endpoint nội bộ để test. 

## Phát và lỗi

| Nguồn / phép thử | Trạng thái | Bằng chứng |
|---|---|---|
| YouTube oEmbed | PASS metadata | `FN7ALfpGxiI` HTTP 200, 282 ms; `60ItHLz5WEA` HTTP 200, 125 ms; `M7lc1UVf-VE` HTTP 200, 140 ms. Cả ba có title, author và thumbnail. |
| Video công khai trên Android | PLAYBACK VERIFIED | Hai MV chính thức Việt Nam/quốc tế phát trong official IFrame, có event `ready → playing → paused`. Ở MV Việt Nam, player hiển thị tiến độ 0:23/4:39 và ảnh video thực. Hành vi quan sát là playback video, không chỉ tải thumbnail hoặc preview. Video ví dụ của Google tải đến `ready`, chưa thử phát. |
| Nhạc cục bộ trên Android | PLAYBACK VERIFIED | Tắt Wi-Fi và dữ liệu di động, `Active default network: none`. Chọn WAV tự tạo qua SAF, tìm `poc-tone` được một tệp. Log có start, pause, resume và completion. WAV mono 16 kHz, 16 bit, 12 giây, âm 440 Hz. |
| IFrame khi mất mạng | PASS xử lý lỗi và khôi phục | Với default network trống, IFrame báo `error:TIMEOUT`. Khôi phục mạng rồi nhấn **Thử lại** trên cùng màn hình, IFrame nhận `ready`. |
| Audius stream khả dụng | PASS HTTP media, NOT_TESTED Android decoder | Track “Been Estranged [LO-FI]” của Neutral Bliss có cờ streamable, không ghi nhận stream gate. GET Range 0–31 vào endpoint stream công khai trả 206, `audio/mpeg`, 2.047 ms, 32 byte, mở đầu ID3 `49443304`. Đây là kiểm tra đường stream, chưa thử nghe hoặc đo toàn bộ bài. |
| Jamendo playback | BLOCKED | Endpoint search báo code 11, chưa lấy được track phù hợp để thử. |
| iTunes, Spotify Embed, SoundCloud Widget | NOT_TESTED playback | Chỉ kiểm metadata hoặc khả năng endpoint; không suy quyền phát từ HTTP 200. |
| Nguồn radio | PASS danh bạ, NOT_TESTED playback | Radio Browser tìm theo VN trả 200, khoảng 1.000 ms, có 99.8 Radio, Bolsa Radio VN, CHẠM RADIO. Cờ check của danh bạ không xác nhận quyền phát. |
| LRCLIB | PASS API đọc | “Nơi Này Có Anh” + “Sơn Tùng M-TP” HTTP 200, 516 ms, rỗng. “Faded” + “Alan Walker” HTTP 200, 672 ms, 3 kết quả đầu có lyric sync. Không lưu lyric. |

## PoC Android

- **BUILD SUCCESS.** `gradlew.bat :app:assembleDebug :app:testDebugUnitTest --console=plain`. Build và test mẫu của repo chạy thành công, 1 test, 0 lỗi. `:app:lintDebug` không có lỗi, 9 cảnh báo về JavaScript WebView có chủ đích, style/autofill và cấu hình/tài nguyên có sẵn.
- **EMULATOR VERIFIED.** ADB debug install trả `Success`, launch Activity trả `Status: ok`. Smoke test qua UI Automator/ADB và logcat trên Pixel_4.
- **MOCK ONLY.** Chọn Fixture và tìm `Lo-fi` trả 1 hàng “Bản thử Lo-fi & Piano”, tên kênh mẫu, cờ không phát, thử lại vẫn 1 hàng. Đây là kiểm thử lọc JSON và giải mã HTML entity, không đại diện cho kho YouTube.
- **BLOCKED** cho search YouTube thật trong app. UI báo thiếu key và có nút thử lại. Tìm với ô rỗng báo lỗi nhập từ khóa. Callback mạng, thumbnail live và luồng từ search có credential đến player chưa chạy được.
- **PASS** cho việc đồng ý để mở YouTube lần đầu. Sau khi tắt tính năng qua màn chính sách trong app, mở lại mẫu Faded hiển thị hộp đồng ý.

Tái kiểm tra một cách ngắn: cài APK debug, mở app, thử search rỗng, chọn Fixture và tìm `Lo-fi`. Mở nút thử video công khai, chọn mẫu, đồng ý điều khoản YouTube và dùng Play/Pause trong IFrame. Với tệp cục bộ, dùng nút chọn tệp Android và một tệp WAV do bạn có quyền sử dụng. Đọc log bằng `adb logcat -d -s MusicPoc:I *:S`. Bằng chứng dưới đây chỉ lưu ID video công khai, trạng thái, HTTP code và thời gian.

```text
YouTube Data API: missing key
Fixture results: 1
YouTube IFrame FN7ALfpGxiI: ready
YouTube IFrame FN7ALfpGxiI: playing
YouTube IFrame FN7ALfpGxiI: paused
YouTube IFrame 60ItHLz5WEA: ready
YouTube IFrame 60ItHLz5WEA: playing
YouTube IFrame 60ItHLz5WEA: paused
YouTube IFrame M7lc1UVf-VE: ready
12:51:52.683 Local audio started
12:51:55.396 Local audio paused
12:52:00.062 Local audio started
12:52:09.656 Local audio completed
12:52:31.707 YouTube IFrame FN7ALfpGxiI: error:TIMEOUT
12:53:58.351 YouTube IFrame FN7ALfpGxiI: error:TIMEOUT
12:54:09.679 YouTube IFrame FN7ALfpGxiI: ready
```

**NOT_TESTED** trên thiết bị thật, vùng IP Việt Nam, codec MP3/FLAC, media session nền cục bộ, màn hình khóa, quyền URI sau khởi động lại và video nhúng bị giới hạn vùng. TASK 00 chỉ thử video foreground và media cục bộ bằng MediaPlayer.
