# Kết quả kiểm thử TASK 09D

**Nghiệm thu SoundCloud permalink → MP3 → MediaStore → offline: BLOCKED. Số MP3 SoundCloud mới:0.**

## Live Android
Pixel_4 API37 x86_64/user0; Chaquopy17.2.0, Python3.13.16, yt-dlp2026.11.23. ADB chỉ cài/điều khiển test, không resolve trên PC hoặc phục vụ file.

| Ca | Kết quả thực |
|---|---|
| Hiraeth chưa có trong thư viện | ID838919956, CC-BY, public/ALLOW; download disabled → không gọi original endpoint |
| The Following | ID343609555, public/ALLOW, uploader bật tải/còn lượt; GET original download →401 |
| Nút Tải MP3 | Capture permalink hiện tại tự động; SC_BEGIN đúng page; không dán link |
| Playlist6 bài | Next xóa identity cũ ngay; Widget xác minh I Walk With Ghosts → Life In Silico; không resolve toàn playlist |
| Late resolver result | Transport có điều khiển trả muộn sau selection bị hủy; callback không được chuyển tiếp |
| Descriptor contract | Sai generation/quyền/header Authorization bị reject; chỉ kiểm metadata/validator, không dùng media fixture |
| YouTube09C | Resolver Android trả CANDIDATE đúng vxZL0Fizx-E; không tải lại file09C |
| SoundCloud online | Hai bài thử Widget PLAY, position>1000ms; ảnh/PLAY_PROGRESS thật |
| Local/background | File09C SHA256 không đổi; offline, Home, screen off, active notification PASS |
| Download Manager | Adapter hiện job cũ, sourceKeys unique, completed count không đổi |
| Room | integrity ok/schema3;11download,23local track không đổi từng hàng |
| New SoundCloud MediaStore/MP3192/offline | NOT_VERIFIED, không có nguồn original được phép lấy không đăng nhập |

## Số lượng
- Unit58/58,0fail/error/skip;53 cũ+5 mới.
- Instrumentation chính5/5 assertions,35,067s:2 guard,1playlist,1YouTube/local regression,1Hiraeth blocked handling.
- Nguồn thứ hai1/1 assertions,15,647s: xử lý401, không phải PASS download.
- Manager sau sửa harness1/1,3,065s.
- Lượt manager đầu failed do test đọc một LiveData mới chưa observe; giữ manager-first-attempt.log. Sau sửa đọc adapter thực, manager-regression.log PASS. Không thay DownloadManagerActivity.
- Build debug opt-in/normal/handoff PASS. Lint0 errors/5 warnings hiện có, không suppress hàng loạt.

## Dữ liệu
Favorite1, playlists2, playlist entries22, cover1, saved link1, local tracks23, download tasks11 giữ nguyên từng hàng. History10 còn mọi primary key; một hàng cập nhật do phát lại bài local. Listening events82→83;82 hàng cũ nguyên. Snapshot XML hợp lệ và được cập nhật sau playback, không reset.

## Minh chứng
- logs/hiraeth-resolver-result.json: download disabled, không signed locator.
- logs/following-resolver-result.json: original download HTTP401, không auth retry.
- logs/android-live.log: SC_BEGIN/SC_RESULT, PLAYLIST_IDENTITY, playback positions và manager.
- logs/youtube-regression.json và youtube-existing-mp3-sha256.txt: chỉ hồi quy09C.
- logs/room-preservation.json, source-comparison.json, unit-summary.json và lint-results.txt.
- screenshots/hiraeth-01-current-track.png, hiraeth-02-resolver-result.png.
- screenshots/following-01-current-track.png, following-02-resolver-result.png (thông báo cần đăng nhập).
- screenshots/06-playlist-current.png,07-local-regression.png,08-download-manager.png.

Không nghe kiểm chứng loa vật lý: emulator no-audio; trạng thái nghe dựa Widget/Media3 position và notification. Không chạy stress, không tạo fixture hoặc tải file từ website khác để thay phép thử.
