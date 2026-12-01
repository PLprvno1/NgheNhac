# TASK 09D – SoundCloud URL to MP3
Ngày 30/11/2026, Asia/Bangkok. Project F:\NgheNhac.

## Kết quả
**PARTIAL về triển khai; BLOCKED nghiệm thu SoundCloud → MP3. Chưa tạo MP3 SoundCloud mới.**

Resolver chạy thật bằng yt-dlp trong Android, nhận đúng permalink của bài đang phát và phân biệt được quyền tải/file gốc với stream để nghe. Hai phép thử trả kết quả:
- Hiraeth (CC-BY), Scott Buckley: metadata HTTP200, ID838919956, license=cc-by, nhưng downloadable=false/has_downloads_left=false → UPLOADER_DOWNLOAD_DISABLED.
- The Following, 80M: metadata HTTP200, ID343609555, downloadable=true/has_downloads_left=true, nhưng endpoint tải original trả HTTP401 → ORIGINAL_REQUIRES_AUTH.

Không chuyển sang stream, website khác, file cũ hoặc mapping khi gặp hai lỗi này. Đây không phải lỗi import Python, thiếu FFmpeg/Deno hay yt-dlp không khởi chạy. Blocker hiện tại là thiết lập quyền tải của bài đầu và yêu cầu xác thực của dịch vụ ở bài thứ hai.

## Đã triển khai
- Tận dụng Chaquopy17.2.0/Python3.13.16/yt-dlp2026.11.23 và cùng singleton runtime/worker của TASK09A/09C.
- SoundCloudDownloadRequest capture permalink/generation; chỉ nhận một bài, loại URL playlist/profile/private.
- Widget getCurrentSound xác minh lại bài khi bấm Tải MP3. Next/Previous/Skip và PLAY thay bài làm mất hiệu lực identity cũ ngay, trước khi metadata mới đến.
- SoundCloud resolver dùng uploader-enabled original download; không bật HLS, stream fallback, tài khoản, cookie hoặc retry sau từ chối truy cập.
- Descriptor identity/permission/header/first-party được kiểm; nối vào registry RAM, DownloadUi/Download Manager cũ, MediaCodec/LAME/MediaStore cũ.
- Trạng thái nút dựa resolver/job thực; phân biệt đang xác định nguồn, unavailable/auth, thất bại, tải/chuyển/hoàn tất.
- Không lưu signed locator/client identifier/cookie/token vào Room hoặc log. Room schema giữ3.

Đường từ descriptor original hợp lệ đến file MP3 được nối bằng code nhưng **chưa được nghiệm thu live với SoundCloud**, do chưa có descriptor original được dịch vụ cho phép lấy không đăng nhập. Không gọi khả năng này là hoàn tất production.

## Kiểm thử/hồi quy
- 58/58 unit PASS, gồm5 test mới cho request/generation/media origin/redirect.
- Instrumentation đợt chính5 test assertions PASS; thử nguồn thứ hai1 test PASS về xử lý blocker; Download Manager1 test PASS. Tổng7 lượt đạt trên6 method, không phải7 lượt tải thành công.
- YouTube Direct Resolver: gọi thật trên Android, CANDIDATE đúng ID của TASK09C.
- SoundCloud Widget: phát online và position tăng; playlist thực6 bài, đổi từ I Walk With Ghosts sang Life In Silico, xác minh lại current sound.
- Local MP3 TASK09C: nghe khi cả WiFi/mobile tắt, Home position1493→2597ms, screen-off2891→3919ms, notification tồn tại. Đây chỉ là hồi quy local, không tính SoundCloud PASS.
- Download Manager: hiện các job cũ, source key không trùng, không tạo transfer mới.
- Build opt-in và build thường PASS; lint0 errors/5 warnings hiện có.
- Room integrity=ok/version3; 11 download và23 local track giữ nguyên từng hàng. Favorite, playlist, entries, covers, saved links giữ nguyên. History một hàng được cập nhật và thêm một listening event do phát hồi quy; không mất primary key. Snapshot XML hợp lệ, thay đổi theo bài vừa phát.

Có một lượt harness Download Manager ban đầu chờ LiveData mới chưa được observe nên timeout. Đã sửa test đọc adapter đang được UI observe; chạy lại PASS, không sửa engine để che lỗi. Log cả hai lượt được giữ.

## Bàn giao
Bản debug opt-in đã cài trên Pixel_4/user0. Các bài online vẫn dùng Widget; MP3 local dùng player/service cũ. Không có file SoundCloud mới để giới thiệu là tải thành công.

Xem [SOUNDCLOUD_RESOLVER](SOUNDCLOUD_RESOLVER.md), [DOWNLOAD_INTEGRATION](DOWNLOAD_INTEGRATION.md), [TEST_RESULTS](TEST_RESULTS.md), [KNOWN_LIMITATIONS](KNOWN_LIMITATIONS.md), [USER_ACTION_REQUIRED](USER_ACTION_REQUIRED.md). Log và ảnh nằm trong logs/ và screenshots/. Không ZIP, release/AAB, stress test, commit/push hoặc chuyển task.
