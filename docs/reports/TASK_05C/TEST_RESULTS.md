# Kiểm thử TASK 05C

Pixel_4 API 37, bản debug cài cập nhật qua ADB. Bài local là các fixture tổng hợp với ảnh bìa và lời thử do TASK 05B tạo. Kiểm tra online dùng IFrame và Widget chính thức. Xác nhận âm thanh qua phiên audio Android.

| Hạng mục | Trạng thái | Quan sát |
| --- | --- | --- |
| Debug, test, lint | PASS | Gradle assembleDebug, testDebugUnitTest, lintDebug và assembleDebugAndroidTest. 24 unit test đạt. Lint 0 lỗi, 12 cảnh báo |
| Tốc độ thực và giao diện | PASS | Hai instrumentation test đạt. Đồng hồ nội dung tiến 696 ms ở 0.75x và 1.429 ms ở 1.5x trong hai khoảng đo 950 ms. Bottom Sheet phản ánh tốc độ và đặt lại được 1.0x |
| Tua ±10 giây | PASS | Lùi chặn ở 0, tiến tới 10.000 ms, tiến gần cuối chặn ở 99.999 ms của fixture. Lệnh gắn media ID cũ không đổi vị trí bài mới |
| Queue, Shuffle và ngữ cảnh | PASS | Chọn A từ Thư viện, thấy đúng A/B/tone. Kéo B xuống sau tone, phát B từ mục sắp phát và vẫn 1.5x. Queue hiện thứ tự Media3 với Shuffle. Đường gọi Library, Favorites, Recently Played và tìm cục bộ đều dùng danh sách adapter; chỉ Library kiểm trực tiếp |
| Force Stop và Repeat All | PASS | 3 entry ID, ID bài hiện tại, vị trí 22.449 ms và Shuffle order, Repeat All giữ nguyên. Khôi phục paused ở 1.0x |
| Lyrics tốc độ, seek, xoay | PASS | Lyrics đi theo vị trí ở 1.5x, tua +10 chọn đúng dòng. Xoay sang ngang rồi dọc giữ lời, offset và cùng vị trí lúc Pause |
| Lyrics Repeat One và tự chuyển | PASS | Repeat One ở tốc độ 1.5x trở về dòng đầu. Tắt Repeat, phát qua EOS A → B (TXT) và B → fixture không lời |
| Audio Focus | PASS | Một AudioFocusRequest từ client kiểm thử riêng trong cùng tiến trình làm Media3 tạm gián đoạn và tự tiếp tục khi trả focus tạm thời. Mất focus lâu dài dừng và giữ Pause |
| YouTube tìm kiếm, chọn và Trước/Tiếp | PASS | Truy vấn thật trả 10 mục. IFrame phát mục đầu, chạm danh sách phát mục 2, nút Tiếp và Trước chuyển qua mục 3 rồi quay lại. Panel thể hiện index và tiêu đề |
| YouTube tự chuyển | PASS | Sau khi video đầu dài 16 giây chạy đến hết, IFrame phát video thứ hai, giao diện đổi thành 2/10 và cập nhật tiêu đề On My Way. Callback ENDED riêng không xuất hiện trong log Android. |
| SoundCloud playlist và khôi phục | PASS | Mở playlist 6 mục từ Share Intent. Widget phát mục đầu, chọn mục có index 1, tiến độ tăng. Rời rồi quay lại hiển thị Phát tiếp từ 00:04 và chờ Play. Sau thao tác Play, Widget báo SEEK đúng index đến 4.960 ms |
| Điều phối Local và trình nhúng | PASS | Mở SoundCloud khi Local phát làm Local dừng. Lệnh media Play hệ thống khi Widget mở không làm Local phát lại. Rời Widget rồi mở YouTube, Local vẫn dừng |
| YouTube Shuffle/Repeat, Mini Player nhúng | NOT_SUPPORTED | API playlist có Shuffle/Loop nhưng shell chưa triển khai. Mini Player chỉ dành cho Media3 |
| Room và dữ liệu cũ | PASS | Sau cài đè bản debug cuối, schema vẫn là 1, giữ bài thiết bị có từ TASK 04B lẫn lời của fixture TASK 05B |
| Tai nghe và loa vật lý | NOT_TESTED | Emulator không có đường kiểm tra tai nghe vật lý trong lượt này |

[Log Gradle](logs/gradle-summary.log) · [Log smoke đã lọc](logs/pixel4-smoke.log)
