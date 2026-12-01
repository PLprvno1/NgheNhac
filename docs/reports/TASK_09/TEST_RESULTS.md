# Kết quả kiểm thử TASK09
## Build và tự động
| Ca | Kết quả |
|---|---|
| assembleDebug + assembleDebugAndroidTest offline |PASS bản cuối, không release |
| testDebugUnitTest |PASS43; không failed/skipped |
| lintDebug |PASS0errors/6warnings |
| Task09UiTest3 + Task08PersonalizationTest2 + Task07StatsTest1 |PASS6 |
| Task05CPlaybackTest + Task07AudioToolsTest + Task07BConversionTest |PASS7 |
| AndroidRuntime app fatal trong lượt kiểm tra |Không ghi nhận; không thay cho thử mọi thiết bị |

Task09UiTest kiểm thumbnail2048x1024 xuống≤640, màu/aspect và ảnh hỏng; tap/drag/accessibility click handle; repository local tìm “Hoàng hôn” khớp metadata không dấu sẵn có. Không thêm dữ liệu nghe giả.

Bảy test hồi quy native kiểm speed/focus/seek, lyrics/repeat/EOS/rotation, timer/EQ/PCM, conversion bốn định dạng/cancel/source integrity. Fixture nằm trong phạm vi test debug hiện có; không thay thế các ca phát provider thật.

## Smoke trên ứng dụng thật
| Ca | Kết quả |
|---|---|
| Home4Quick, các mix/playlist/Wrapped |PASS |
| Search local, IME, Back giữ kết quả |PASS |
| YouTube search + official player |PASS playing event thật |
| SoundCloud search + Widget |PASS progress>1s, PAUSE thật, Back giữ17results |
| Tavily runtime |PASS /usage200 free, /search200;1credit, raw20results |
| Local Full/Mini/seek/Next/Previous |PASS |
| Favorite thêm/rút trên bài chưa thích |PASS giữ Favorite gốc |
| Shuffle/Repeat + snapshot |PASS polling sau debounce180ms |
| Queue drag |PASS upcoming đổi thứ tự, count19 giữ nguyên |
| Playlist cũ/add-tracks UI |PASS mở; không sửa playlist |
| Settings/About/licenses/Developer Tools |PASS |
| Wrapped pages/preview/Android share chooser |PASS, không gửi ra ứng dụng khác |
| Light/System/320dp-font1.3/landscape/motion0 |PASS trong phạm vi mô tả ACCESSIBILITY_REVIEW |
| OGG thật đã có từ07B → MP3 |PASS jobCOMPLETED audio/mpeg2576306bytes; SHA256nguồn giữ nguyên |
| MP3 mới khi tắt mạng → launcher/notification |PASS |
| Room/data |PASS schema3, integrity ok; các dòng baseline bảo toàn |

## Điều chỉnh harness
Lượt đầu chọn file ở Recent/Downloads DocumentsUI không tìm được file adb-push; đã dùng Internal storage/Download và chọn được. Tên output lấy metadata nên khác basename. Bản sao DB đang ghi từng bị inconsistent do copy DB/WAL riêng; dừng app rồi copy sạch và integrity_check ok — không phải lỗi DB ứng dụng. Một số assertion snapshot/tên SC và resource ID Queue được sửa theo trạng thái thực; bằng chứng sau kiểm lại ghi rõ trong log. Không tính timeout ban đầu là PASS.

## Phần chưa thử/giới hạn
- **NOT_TESTED:** điện thoại thật, runtime ARM/API24, TalkBack, font2.0/tablet, thư viện lớn, leak profiler, thu hồi URI/quyền, đầy bộ nhớ, mọi quota/missingkey/error network/retry, CRUD xóa dữ liệu cá nhân.
- **PARTIAL:** hiệu năng mẫu nhỏ software GPU; không phải benchmark.
- **NOT_SUPPORTED:** playback provider như native background ở mọi trạng thái, chuyển mọi video/link SC thànhMP3.
- **BLOCKED theo nguồn:** direct download chỉ dùng nguồn/file có quyền và mapping hiện có; không tháo bỏ giới hạn.
- Không có FAIL app còn tái hiện trong các smoke đã kiểm lại; không suy ra toàn bộ ứng dụng đềuPASS.

Ảnh:14ảnh chính, before và responsive bổ sung. Các ảnh là screencap Emulator thực; placeholder artwork phản ánh file không có cover, không phải mockup.

## Kiểm tra cuối 30/11
Sau khởi động lại Emulator, mở Nhạc đã tải và đợi danh sách/count nạp xong mới chụp ảnh09:21bài/121MB. Snapshot đang pause mở lại được. Font/density/rotation/animation so khớp cấu hình trước test.
Database copy khi app dừng: schema3, integrity ok, local_tracks21, listening_history8, listening_events74, saved_links1, download_tasks9; Favorite/playlist/entry/cover và8download cũ khớp hash.
UIAutomator shell có lỗi UiAutomationService already registered trong một lượt dump chồng nhau; đây là process công cụ dump, không phải crash com.example.nghenhac. Lượt chụp sau đã đạt.
Emulator chạy headless/no-audio; playback được xác nhận bằng state/progress/sự kiện provider và PCM instrumentation. Không khẳng định đã nghe loa vật lý.
