# TASK 09A — Embedded Python URL Resolver
Thực hiện ngày 30/11/2026 tại F:\NgheNhac. Java/XML, AGP9.3.3, minSdk24, target37, Media3 1.11.1, Room 3.

## Kết quả nghiệm thu
**PASS phần cốt lõi trên Pixel_4 API37 x86_64; đạt LEVEL 8.** Python chạy trong Android, không dùng kết quả resolver từ PC để giả lập. Bản thử vẫn opt-in; bản debug thường hoạt động và không đóng gói Python.

Chuỗi đã chạy thật:
URL trang CCC → yt-dlp trong CPython Android → descriptor được Java kiểm tra → TransferService/DownloadRepository cũ → HTTPS → xác minh MP3 → MediaStore → cùng NativePlayback/Media3 → offline/background/notification.

- Chaquopy 17.2.0, Python runtime3.13.16 thuộc dòng3.13, yt-dlp 2026.11.23 được pin.
- Bản ghi Lightningtalks, Sarah/Entropia/CCC; metadata2635 giây. Trang công bố CC BY4.0, có audio MP3 chính thức. [Trang nguồn](https://media.ccc.de/v/gpn21-6-lightningtalks)
- Output42.175.542 byte, audio/mpeg, duration thực2.635.920ms. Music/NgheNhac, is_pending=0.
- MP3 gốc đi nhánh giữ nguyên byte, không gọi LAME; codec được Android xác minh. Attribution lưu riêng, Room không lưu locator media.
- Tắt WiFi/mobile, phát ở launcher: position tăng hơn1 giây và có notification.
- 47 unit test đạt. Instrumentation cuối:8 trên bản thường,8 trên bản opt-in,3 kiểm tra file/offline bổ sung; có ca trùng giữa cấu hình, không phải19ca độc lập.
- Lint0 errors/5 warnings ở build clean cuối. Không nâng dependency cũ để giảm warning.
- Room 3, integrity ok. Favorite, playlist, entry, cover, saved link và9download baseline giữ nguyên từng dòng; history/events baseline cũng được đối chiếu.

## Giới hạn phân biệt
| Phạm vi | Trạng thái |
|---|---|
| CCC duy nhất đã xác minh, runtime x86_64 |PASS LEVEL 8 |
| Bản debug thường không Python |PASS build/run |
| Hai mapping độc lập YouTube/SoundCloud cũ |PASS file/capability; không trích stream nền tảng |
| Tải trực tiếp YouTube/SoundCloud qua Python |BLOCKED, adapter không mở |
| HLS/DASH/DRM/playlist/live |NOT_SUPPORTED |
| ARM64 packaging/ELF |PASS cấu trúc; runtime NOT_TESTED |
| Điện thoại thật/trang nhớ16 KB thực |NOT_TESTED |

APK clean: thường12.581.326 byte; opt-in54.696.427 byte. PSS mẫu trước/sau khởi tạo Python97.646→136.385 KB. Không tuyên bố nhẹ hoặc nhanh tương đương bản thường; xem APK_SIZE_AND_RUNTIME_COST.

Không có Python Bridge, adb reverse, PC HTTP server hay executable Windows trong runtime. ADB chỉ cài/điều khiển phép thử. Không tạo player/downloader mới, không sửa Home/Search/engines nền tảng, không đổi API key, không mua dịch vụ hoặc dùng Tavily credit. Không build release/AAB, không commit/push, không TASK10, không ZIP.
