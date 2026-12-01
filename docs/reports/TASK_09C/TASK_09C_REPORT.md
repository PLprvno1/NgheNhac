# TASK 09C – YouTube yt-dlp Android integration
Ngày: 30/11/2026, Asia/Bangkok.

## Kết luận
**PASS kỹ thuật toàn luồng trên một video thử nghiệm có bản ghi phát hành CC0.** Android nhận URL video hiện tại, chạy yt-dlp cục bộ, nhận locator audio first-party, tải M4A thật và chuyển thành MP3 CBR 192 kbps bằng pipeline có sẵn. Không sử dụng mapping, Wikimedia, CCC, fixture hoặc file MP3 cũ để nghiệm thu.

Đây là kết quả có phạm vi: một video công khai trên Pixel_4 x86_64/API 37, tại thời điểm kiểm thử. Không khẳng định mọi video hoặc mọi mạng đều tải được, không suy diễn quyền đối với bản ghi thành sự chấp thuận riêng của YouTube cho extractor.

## Input và output thực tế
- Input: [video vxZL0Fizx-E](https://www.youtube.com/watch?v=vxZL0Fizx-E), Fugue No.2 in C minor BWV847, Kimiko Ishizaka/OpenGoldberg.
- Người dùng nhấn nút Tải MP3 hiện có. IFrame identity verifier xác nhận video hiện tại; canonical URL được tạo tự động, không dán link.
- Player API trả đúng video ID, playability OK, ba audio locator trực tiếp, không signatureCipher/n/DRM trong các audio entry được ghi nhận.
- Resolver chọn M4A/AAC; transport media nhận HTTP 302 → 200 từ googlevideo.com.
- Job mới: `YTDLP_YOUTUBE:vxZL0Fizx-E`; không trùng `YOUTUBE:vxZL0Fizx-E` của mapping cũ.
- Output: `Music/NgheNhac/J.S. Bach, Well-Tempered Clavier Book 1, Fugue 2, C Minor, BWV 847, Kimiko Ishizaka [7ebcadc4].mp3`.
- 2.776.310 byte; MIME audio/mpeg; thời lượng 115.670 ms; MPEG frame kiểm được 192.000 bit/s; MediaStore is_pending=0.
- SHA-256: `93b758076036e7048aed7e5c0a3162d7f592d900f6451607f038ec4e12c1584a`.
- File mới được lập chỉ mục vào Nhạc đã tải/local_tracks; Media3 có sẵn phát được khi tắt cả WiFi và mobile data, về Home, tắt màn hình; notification hoạt động.

## Triển khai
Chuyển nghiệp vụ YoutubeDL một video của `Tai_am_thanh_Windows/app.py` sang module Python embedded. Không bê Windows subprocess/FFmpeg/Deno/WinGet vào Android. Python chỉ resolve descriptor; download service, MediaCodec, LAME và MediaStore hiện có thực hiện tải/chuyển/lưu.

Descriptor được ràng buộc video ID và generation, giới hạn audio HTTPS first-party, bỏ nguồn cần challenge/token/DRM, kiểm expiry và redirect cùng media ID/itag. Chỉ chuyển User-Agent do extractor cung cấp. Locator có chữ ký giữ trong RAM, không lưu Room hoặc báo cáo; attribution chỉ chứa canonical watch URL.

Chế độ trực tiếp đi trước đường mapping khi bật debug flag, và không fallback mapping nếu lỗi. UI, Room schema, MP3 encoder và playback engine giữ nguyên. Các job/file cũ được bảo toàn.

## Kiểm chứng
- Instrumentation end-to-end thực tế: **1/1 PASS**, 85,088 giây; kiểm output mới, chuyển đổi, MediaStore, offline và nền.
- Unit: **53/53 PASS**, gồm ba kiểm thử mới cho phạm vi URL/redirect.
- Build debug có Python/direct resolver và build debug thường: PASS. Lint: 0 errors, 5 warnings hiện có.
- Room integrity_check=ok, version=3. Mọi hàng cũ ở mọi bảng so sánh còn nguyên; thêm một download, local track, history và listening event.
- Playback Snapshot XML hợp lệ, thay đổi theo bài mới đã phát; không reset snapshot.

Bốn lượt chẩn đoán trước lượt tải cuối từng gặp “The page needs to be reloaded”, thiếu URL trong web response và lỗi lọc protocol chưa được điền khi process=False. Chúng không được tính là tải thành công. Cấu hình cuối dùng lựa chọn mặc định upstream của yt-dlp khi không có JS runtime; log thực tế cho thấy VISIONOS, không vòng lặp thử client sau từ chối truy cập. Bộ lọc dùng scheme HTTPS thực khi protocol chưa được suy ra.

## Trạng thái bàn giao
Bản debug bật resolver đã được cài trên emulator user 0. Build mặc định vẫn không tự kéo Python vào project; xem [USER_ACTION_REQUIRED](USER_ACTION_REQUIRED.md) để tái tạo đúng cấu hình. Không có APK release, ZIP, commit/push hoặc dịch vụ tính phí.

Chi tiết: [TEST_RESULTS](TEST_RESULTS.md), [DEPENDENCY_REVIEW](DEPENDENCY_REVIEW.md), [ARCHITECTURE](ARCHITECTURE.md), [KNOWN_LIMITATIONS](KNOWN_LIMITATIONS.md), [SOURCE_AUTHORIZATION](SOURCE_AUTHORIZATION.md). Minh chứng trong [logs](logs/) và [screenshots](screenshots/).
