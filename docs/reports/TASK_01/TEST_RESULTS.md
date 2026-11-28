# Kết quả kiểm thử TASK 01

Kiểm tra 27/11/2026, giờ Việt Nam. Windows 11 x64, Gradle 9.5.0, AGP 9.3.3, JDK 17 launcher/JDK 25 daemon, SDK compile/target 37, minSdk 24. Pixel_4 API 37, x86_64, WebView 149.0.7827.5. Package và SHA-1 debug khớp TASK 00B. Các mẫu audio là tone tự tạo, không có nhạc của bên thứ ba.

| Hạng mục | Trạng thái và bằng chứng |
|---|---|
| Build, phụ thuộc và unit test | **PASS**. Check AAR metadata, assemble debug, assemble debugAndroidTest, lintDebug và 3 unit test. Unit test kiểm tra namespace và capability của TrackKey, cùng ánh xạ lỗi YouTube. |
| Cài đặt và Navigation | **PASS**. Cài bằng ADB, mở MainActivity. Chuyển Trang chủ, Tìm kiếm, Thư viện, Yêu thích. Mở Cài đặt và AudioPlayer bằng Intent. Trở lại bộ khung qua Back. |
| Android menus | **PASS**. Options Menu mở Cài đặt. SubMenu theo thời lượng đưa WAV ngắn lên đầu, theo tên đưa MP3 “A Native Sample” lên đầu. ContextMenu mở thông tin và thêm/bỏ yêu thích. |
| Fixture và trạng thái khi đổi tab | **PASS**. Fixture `Lo-fi` hiển thị “Bản thử Lo-fi & Piano” với nguồn mẫu. Đổi sang Trang chủ và quay lại Search giữ kết quả. |
| SAF và MediaStore | **PASS**. SAF nhận MP3, đọc title “A Native Sample”, artist “Fixture Artist” và album “Task 01 Lab Audio”. Sau khi cấp quyền audio, MediaStore hiện cả WAV từ thư mục Music. Bản sửa kết hợp hai URI của cùng MP3 thành một hàng. |
| Room | **PASS**. Thêm yêu thích qua ContextMenu, observe trong tab. Force-stop rồi khởi chạy lại vẫn đọc được. Bỏ yêu thích, danh sách trống và file MP3 gốc vẫn tồn tại trong Download. “A Native Sample” xuất hiện trong Nghe gần đây sau khi phát và khởi chạy lại. |
| Regression lỗi HTTP | **PASS** qua unit test ánh xạ. Scope smoke test giữ key hợp lệ. |

Lượt đầu build báo lỗi tên style Material3 và thiếu import MediaMetadata, sau khi sửa build thành công. Trong smoke test đầu, công cụ UI không tìm được trạng thái idle khi UI cập nhật tiến trình mỗi 400 ms. Tăng chu kỳ cập nhật UI lên một giây và chạy lại.

## Media3

- **PASS** cho MP3 và WAV nguồn cục bộ. Player trong Activity đọc artist và thời lượng 02:00 của MP3. Đổi từ Main sang AudioPlayer giữ session phát.
- **PASS** cho Pause, Resume và Seek. Android MediaSession báo `PAUSED` ở 27.980 ms, `PLAYING` từ 28.213 ms và sau thao tác Seek báo 39.024 ms.
- **PASS** cho Next và Previous. Nút Next chuyển “A Native Sample” sang WAV kế tiếp “nghenhac-poc-tone”, Previous trở về MP3. Kiểm tra bằng title và position của MediaSession để tránh đo trễ theo lần dump UI.
- **PASS** cho native background và media notification. Sau Home, session vẫn `PLAYING` với tốc độ 1,0. NotificationRecord của app còn hoạt động và SystemUI hiện thẻ có title, artist và nút Pause.
- **PASS** cho nút media ở SystemUI. Pause chuyển session sang `PAUSED` ở 25.645 ms, Play chuyển về `PLAYING` ở 25.680 ms. Tắt màn hình vẫn `PLAYING` ở 28.446 ms.
- **PASS** cho WAV ngoại tuyến. Tắt Wi-Fi và dữ liệu di động, kiểm tra default network trống, chọn WAV qua MediaStore rồi thấy `PLAYING`. Khôi phục hai cài đặt mạng sau test.

## YouTube regression

Chạy AndroidJUnitRunner với `liveYoutube=true` và `verifyAudioPause=true`, nhận **OK (1 test)**. Artwork thực, metadata, hàng kết quả, Explicit Intent, playback và trạng thái được kiểm tra trên mỗi nhánh.

| Truy vấn | HTTP search / videos | Kết quả | IFrame và playback |
|---|---|---:|---|
| Nơi Này Có Anh | 200 / 200, 1.791 / 85 ms | 10 | `FN7ALfpGxiI`, Play → Pause → Resume, seek 24,0 giây, Back giữ kết quả |
| Faded | 200 / 200, 301 / 82 ms | 10 | `60ItHLz5WEA`, Play → Pause → Resume, seek 24,0 giây, Back giữ kết quả |

- **PASS** khi đổi tab và tái tạo Activity. Vẫn thấy hàng và từ khóa `Faded` sau `ActivityScenario.recreate()`. Mỗi truy vấn thực gửi đúng một search và một batch metadata, dù thử bấm trùng và đổi tab.
- **PASS** cho phối hợp playback. Chạy native trước, vào video đầu nhận `NativePlayback: playing=false` trước IFrame `ready`, Back vẫn pause. Cả hai video có log `foreground left; unload`.
- **Quota TASK 01** dùng **2 `search.list` và 2 `videos.list`** trên emulator. Fixture dùng dữ liệu mẫu trong APK. Các log trên chỉ chứa ID video công khai, trạng thái và thời gian. [Quota](https://developers.google.com/youtube/data/guides/quota_and_compliance_audits)

**NOT_TESTED trực tiếp** trên thiết bị thật, Android trước API 37, codec FLAC/M4A, URI bị thu hồi và đường mở YouTube từ video cấm nhúng. Quota giữ ở hai truy vấn thật nên phân trang Google và lỗi API ngoài mất mạng được kiểm chứng ở TASK 00B, không làm lại bằng key thật trong TASK 01. Lint debug báo **0 lỗi, 11 cảnh báo**.
