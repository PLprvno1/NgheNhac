# Kết quả kiểm thử TASK 00B

Ngày 27/11/2026, giờ Việt Nam. Phép thử chạy trên Windows 11, Gradle 9.5.0, AGP 9.3.3, launcher JDK 17 / daemon JDK 25, Pixel_4 API 37 x86_64, ADB 37.0.1 và Android System WebView 149.0.7827.5. APK debug và APK kiểm thử được cài bằng ADB. 

## Build và xác thực

| Phép thử | Kết quả |
|---|---|
| `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest` | **BUILD SUCCESS**, 2 unit test đạt. Android key error, sai key, API bị tắt, permission, quota, 429 và lỗi server được kiểm tra ở lớp ánh xạ. |
| Package và certificate | **PASS**. Manifest đích đọc từ APK là `com.example.nghenhac`. `apksigner verify --print-certs` và `:app:signingReport` khớp SHA-1 do chủ project cung cấp. Android gửi SHA-1 từ signer hiện tại dưới dạng 40 ký tự hex liền nhau. |
| Search ban đầu từ APK chạy trên emulator | **API AUTHENTICATION VERIFIED**. Bản PoC với key trả 10 kết quả thật cho `Faded` và hiển thị kênh Alan Walker. Phiên bản TASK 00B sau đó trả HTTP 200 cho cả `search.list` và `videos.list` trên cùng key giới hạn. |
| Cấu hình và quyền riêng tư | **PASS**. Tệp key cục bộ khớp quy tắc ignore và không được theo dõi trong Git. Log chẩn đoán ghi HTTP, mã lý do đã lọc, số kết quả, thời gian và ID video công khai. |

## Mẫu tìm kiếm thật

**REAL SEARCH VERIFIED** trên 10 từ khóa của mẫu chính. `search.list` gửi `type=video`, Music category 10, `regionCode=VN`, `relevanceLanguage=vi`, `videoEmbeddable=true` và `videoSyndicated=true`. Sau đó gọi một `videos.list` theo lô cho mỗi trang có kết quả. Số hàng dưới đây là số hiển thị trong Activity. Thời gian là trọn request/phản hồi ứng dụng đọc được, tính riêng từng endpoint trên emulator. Trường thumbnail đã tải và render ít nhất một ảnh mỗi truy vấn. 

| Từ khóa | HTTP search / videos | Hàng | ms search / videos | Ví dụ và mức liên quan |
|---|---|---:|---|---|
| Nơi Này Có Anh | 200 / 200 | 10 | 1877 / 93 | MV chính thức của Sơn Tùng M-TP ở hạng 1, 04:39. Hạng 2 là karaoke. |
| Bật Tình Yêu Lên | 200 / 200 | 10 | 276 / 123 | Bản diễn Làn Sóng Xanh ở hạng 1. MV Lyrics ở kênh Hòa Minzy hạng 2, 03:40. |
| Chúng Ta Của Hiện Tại | 200 / 200 | 10 | 272 / 92 | MV chính thức của Sơn Tùng M-TP ở hạng 1, 14:51. Bản audio từ kênh khác đứng sau. |
| HIEUTHUHAI | 200 / 200 | 9 | 327 / 99 | “Anh Nên Đi Khỏi Đây” từ kênh HIEUTHUHAI, 04:58. |
| Faded | 200 / 200 | 10 | 331 / 82 | Alan Walker ở hạng 1, 03:33. Bản lời 7clouds ở hạng 2. |
| Blinding Lights | 200 / 200 | 10 | 263 / 87 | Hai bản lời từ các kênh khác đứng đầu. Có bản lyric chính thức trên kênh The Weeknd. |
| Shape of You | 200 / 200 | 10 | 372 / 80 | MV chính thức từ Ed Sheeran ở hạng 1, 04:24. |
| Taylor Swift | 200 / 200 | 10 | 287 / 77 | “The Fate of Ophelia” từ kênh Taylor Swift ở hạng 1, 03:59. |
| Lo-fi | 200 / 200 | 10 | 332 / 90 | Bản tổng hợp nhạc lo-fi, nhạc chill tiếng Việt hạng 1, 2:25:23. |
| Remix Việt Nam | 200 / 200 | 10 | 296 / 81 | Nonstop Việt Mix của Việt Mix TV, 1:09:19. Không quy kết bản mix là phát hành chính thức. |

Mẫu chứa 99 hàng có tiêu đề, tên kênh, thời lượng và trạng thái cho phép nhúng. Phân loại chính thức dựa vào tên kênh và mô tả tiêu đề. Tính liên quan có thể cao dù bản đứng đầu là live hoặc lyric. Thị trường truy vấn VN và khả năng phát trên emulator chưa xác nhận định tuyến IP Việt Nam của thiết bị.

## Phát từ kết quả tìm thật

**REAL SEARCH TO PLAYBACK VERIFIED · EMULATOR VERIFIED.** Năm phép thử lấy ID từ hàng kết quả của API, chuyển sang `YouTubePlayerActivity`, xác nhận WebView hiển thị, dùng thao tác chạm để Play/Pause/Resume và đo Seek qua API chính thức. Back trở lại cùng danh sách có bài vừa chọn. Log Activity xác nhận player được dỡ khi mất foreground trong cả năm trường hợp.

| Video từ kết quả | Kênh | ID | Khi phát / pause / resume / sau seek (giây) | Kết quả |
|---|---|---|---|---|
| Nơi Này Có Anh | Sơn Tùng M-TP Official | `FN7ALfpGxiI` | 2,5 / 2,6 / 4,0 / 24,0 | PASS |
| Bật Tình Yêu Lên · MV Lyrics | Hòa Minzy | `VHjMJeLsI0o` | 2,8 / 2,9 / 4,4 / 24,0 | PASS |
| Faded | Alan Walker | `60ItHLz5WEA` | 2,6 / 2,6 / 4,1 / 24,0 | PASS |
| Blinding Lights · Official Lyric Video | The Weeknd | `o6ytLPKscrU` | 2,1 / 2,1 / 3,7 / 23,0 | PASS |
| Nhạc Lofi Chill 2026 | 𝗣𝗿𝗲𝘀𝗲𝗻𝘁? | `1i_UDKdof0M` | 2,4 / 2,4 / 4,0 / 23,0 | PASS |

**FAIL trong lần thử ban đầu.** Tất cả năm player nhận `ready`, nhưng trình điều khiển tự động dùng sự kiện chạm thử nghiệm chưa kích hoạt Play. Chuyển sang lệnh chạm shell của emulator sau khi player hiển thị, chạy lại đúng năm truy vấn playback và đạt `OK (1 test)` qua AndroidJUnitRunner.

Log trích đoạn trong lần chạy đạt:

```text
13:23:47.288 YouTube search.list: HTTP 200 OK elapsedMs=219
13:23:47.512 YouTube videos.list: HTTP 200 OK elapsedMs=220
13:23:48.477 YouTube IFrame VHjMJeLsI0o: ready
13:23:51.197 YouTube IFrame VHjMJeLsI0o: playing
13:23:54.126 YouTube IFrame VHjMJeLsI0o: paused
13:23:54.712 YouTube IFrame VHjMJeLsI0o: playing
13:23:56.152 YouTube IFrame VHjMJeLsI0o: foreground left; unload
13:23:56.422 PLAYBACK VHjMJeLsI0o play=2.8 pause=2.9 resume=4.4 seek=24.0 target=24 duration=219.5 back=retained
```

**NOT_TESTED trực tiếp** trên thiết bị thật tại Việt Nam. Các lỗi key sai, không khớp SHA-1, API tắt và quota cạn được kiểm bằng unit test ánh xạ, cấu hình thật giữ trạng thái hợp lệ. Nhánh video bị chặn và mở YouTube bằng Intent đã kiểm tra mã nguồn. Mẫu thử không có video báo cấm nhúng từ YouTube.

Chạy lại toàn bộ mẫu với `adb shell am instrument -w -e liveYoutube true -e class com.example.nghenhac.YouTubeLiveSmokeTest com.example.nghenhac.test/androidx.test.runner.AndroidJUnitRunner` sau khi cài hai APK và đồng ý chính sách trong app. Thêm `-e playOnly true` để giới hạn ở năm video phát. Mỗi lần chạy sử dụng quota LAB.

## Mất mạng, phân trang và nhạc cục bộ

| Phép thử trên Pixel_4 | Kết quả |
|---|---|
| Mất mạng rồi thử lại | **PASS**. Tắt Wi-Fi và mobile data, xác nhận `Active default network: none`. Tìm `EDM` hiển thị thông báo mất mạng và không gửi request. Bật lại mạng, nhấn **Thử lại**, nhận 10 hàng với HTTP 200/200 và thời gian 1377/1070 ms. |
| Tránh request lặp | **PASS**. Bấm Search khi cùng truy vấn `EDM` còn hiển thị vẫn giữ một lần gọi search. Mẫu chính cũng bấm hai lần khi request đang tải và ghi một lời gọi search cho mỗi ca. |
| Phân trang khi yêu cầu | **PASS**. Bấm **Tải thêm kết quả** gửi một lượt search và một batch metadata. HTTP 200/200, 328/135 ms. Từ 10 hàng lên 19 hàng duy nhất, có một ID trùng giữa hai trang. |
| Kết quả rỗng | **PASS**. Truy vấn đối chứng ngẫu nhiên trả HTTP 200 trong 156 ms, 0 kết quả, UI báo không tìm thấy. Không gọi `videos.list`. |
| WAV cục bộ | **PASS**. Khi thiết bị lại không có default network, chọn tệp WAV thử nghiệm của TASK 00 qua SAF, phát/tạm dừng/phát tiếp và nhận `Local audio completed`. Hai cài đặt mạng được khôi phục sau phép thử. |
| Socket timeout khi vẫn có mạng | **NOT_TESTED** trực tiếp trong TASK 00B. App có thông báo riêng cho `SocketTimeoutException`. |

## Quota đã dùng

| Đợt kiểm tra trên emulator | `search.list` | `videos.list` |
|---|---:|---:|
| Xác thực ban đầu bằng `Faded` trên PoC | 1 | 0 |
| Mẫu chính 10 từ khóa | 10 | 10 |
| Kiểm chứng playback lại trên 5 video | 5 | 5 |
| `EDM` sau khi khôi phục mạng, trang 2 và truy vấn rỗng kết quả | 3 | 2 |
| **Tổng** | **19** | **17** |

Log `search.list: request` và `videos.list: request` dùng để đếm các lượt từ bản TASK 00B. Lượt PoC ban đầu ghi nhận riêng qua thao tác UI. Truy vấn khi thiết bị offline bị chặn trước kết nối. Lần tìm trùng trong lúc tải và lần bấm Search khi cùng kết quả còn hiển thị đều không thêm request. 
