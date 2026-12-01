# TASK 09B — YouTube URL → MP3
Ngày 30/11/2026. Project F:\NgheNhac. **PASS luồng tải mới trên Android cho video đã có mapping nguồn độc lập được cấp quyền.** Không tuyên bố hỗ trợ tải mọi video hoặc trích xuất stream YouTube.

## Phép thử thực tế
Video đang phát: vxZL0Fizx-E, Fugue No. 2 in C minor BWV847, Kimiko Ishizaka. IFrame báo playing; getVideoUrl xác nhận đúng ID, getDuration trả115,501 giây. Không nhập/dán URL trong ứng dụng.

Khi nhấn Tải MP3, ứng dụng đọc identity IFrame rồi tạo canonical watch URL từ item hiện tại. Mapping CC0 đã xác minh dẫn tới đúng bản ghi OGG trên Wikimedia. Input được kiểm SHA-1 trước khi Android decode/LAME encode:
URL YouTube hiện tại → mapping CC0/cùng bản ghi → Download Manager → MediaCodec/LAME192 kbps → Music/NgheNhac → Nhạc đã tải → Media3 offline/background.

| Output mới | Giá trị thực |
|---|---|
| MIME |audio/mpeg |
| Bitrate từ MPEG frame |192000 bit/s |
| Kích thước |2.783.819 byte |
| Duration MP3 |115.984 ms |
| MediaStore |Music/NgheNhac/, is_pending=0 |
| Background offline |Position1017→2219 ms tại launcher; notification có thật |

Journal trước phép thử không có download của video; output tạo sau thời điểm bắt đầu test, attempts=1, taskCOMPLETED. Đây không phải dùng lại MP3 từ TASK 07B. Ghi nhận CONNECTING/DOWNLOADING/CONVERTING/VALIDATING_OUTPUT/SAVING/COMPLETED.

## Phạm vi nghiệm thu
Dùng Android user10 riêng trên cùng Pixel_4 API37 x86_64, cùng package/APK/source/engine. Không đổi package/signature để giả lập. Hồ sơ Owner đã có bài nên phải giữ nguyên file cũ; test user riêng cho phép tải mới mà không xóa dữ liệu.

50 unit test đạt; hai instrumentation có mục tiêu đạt (fresh download đầy đủ, local-first offline). Bản debug thường và opt-in build thành công, lint0errors/5warnings. Owner Room 3, integrity ok, toàn bộ dòng baseline11 bảng và PlaybackSnapshot giữ nguyên hash.

Chaquopy17.2.0/Python3.13.16/yt-dlp2026.11.23 giữ nguyên từ09A. Đường mapping hợp lệ được ưu tiên, không cần gọi Python extractor cho YouTube. Không chạy CCC, không mở extractor/challenge/token/cookie YouTube. Tải trực tiếp stream YouTube và video chưa có phương thức được xác minh vẫn BLOCKED/AUTHORIZATION_REQUIRED.

Không có backend/PythonBridge/PC runtime, không player/downloader mới, không triển khai SoundCloud, không đổi UI hoặc API key. Không chi tiền dịch vụ, không stress, không release/AAB, không commit/push, không ZIP/TASK10.
