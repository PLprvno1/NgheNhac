# Kết quả kiểm thử TASK 08

## Build và test tự động

| Kiểm tra | Kết quả |
|---|---|
| assembleDebug | PASS |
| testDebugUnitTest | PASS – 43 tests, 0 failures/errors |
| lintDebug | PASS – 0 errors, 14 warnings, giữ mức cảnh báo nền TASK 07B |
| assembleDebugAndroidTest | PASS |
| Instrumentation chọn lớp | PASS – 3 tests trên Pixel_4 API 37 |

Unit mới: chuẩn hóa/missing weights, Favorite, listenedMs không duration, score chính xác, tie-break/diversity/30 bài, dedup/exclusion/foreign, cold start, rediscover/timestamp, clear-history, pin bài tụt khỏi top30, YEAR/timezone và partial-qualified. Một method có thể kiểm tra nhiều tình huống.

Instrumentation: Task08PersonalizationTest (2) kiểm tra ContentResolver từ chối URI không tồn tại tại repository boundary và Room query/legacy/checkpoint/clear giữ Favorite + playlist. Task07StatsTest (1) hồi quy query thật/checkpoint/legacy/clear. Dữ liệu test tách Room in-memory; không wipe DB app.

## Smoke trên dữ liệu đang dùng

| Kịch bản | Kết quả |
|---|---|
| Home/Daily Mix dùng thư viện thực; mở màn không đổi Queue | PASS |
| Play All Smart Playlist bằng Media3, 19 mục Queue | PASS |
| Làm mới khi đang phát không thay Timeline | PASS |
| Lưu playlist tên tùy chọn, snapshot độc lập | PASS |
| Favorite ảnh hưởng profile khi refresh; trả lại bộ cũ | PASS |
| Exclude, Undo, Reset | PASS |
| Tắt/bật cá nhân hóa | PASS |
| Rediscover chưa có dữ liệu ≥14 ngày → empty | PASS |
| Wrapped qua trang, 7/30/year/all | PASS |
| SQL = Statistics = Wrapped tại cùng snapshot | PASS |
| Preview/PNG 900×1400/ACTION_SEND chooser | PASS |
| Daily Mix và Playback Snapshot sau force-stop/restart | PASS |
| Home và Daily Mix không mạng | PASS |
| MP3 đã tải không mạng, notification, Mini Player, background | PASS |
| YouTube IFrame hiện và sẵn sàng | PASS; phát video thực NOT_TESTED |
| SoundCloud Widget READY + position tiến lên | PASS |
| Điều khiển pause cuối smoke SoundCloud qua UIAutomator | PARTIAL – dump timeout; đã trở lại Home |
| Gửi PNG tới app nhận bên ngoài | NOT_TESTED |
| History clear với Favorite/playlist giữ nguyên | PASS – test DB riêng |
| Clear history thật người dùng | NOT_TESTED – không thực hiện |

Một lượt automation bị shadow tên hàm top(), sửa harness và chạy kiểm tra PNG độc lập đạt; sau upgrade APK, chooser cũ không còn nên kiểm tra lại precondition đó không áp dụng. Bằng chứng chooser thành công nằm ở smoke trước upgrade, PNG được đọc header riêng. Không coi lỗi harness là pass của một bước chưa chạy.

Không có FATAL EXCEPTION của app trong log AndroidRuntime được kiểm tra. Emulator từng có System UI không phản hồi lúc boot; chọn Wait rồi chạy smoke bình thường.

NOT_SUPPORTED: tính lượt native từ IFrame/Widget; không thêm tracker giả. BLOCKED: không có blocker cho core TASK 08. FAIL còn tồn tại trong các test build/unit/instrumentation: không.

Không stress test, không release/AAB, không commit/push.
