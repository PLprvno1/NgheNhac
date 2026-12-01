# Kiểm thử TASK09A
## Các LEVEL
| Mức | Kết quả thực |
|---|---|
|1Build |PASS normal/opt-in, Chaquopy và hai ABI |
|2Python |PASS3.13.16 trên Android, hàm2+3=5 |
|3yt-dlp |PASS2026.11.23 import + YoutubeDL + exception JSON hỏng |
|4URL |PASS CCCIE nhận canonical page trên Android |
|5Descriptor |PASS identity/MP3/hints + Java validation |
|6Download |PASS HTTPS302CDN→200mirror, file thật qua service cũ |
|7MP3 |PASS42.175.542 byte, audio/mpeg, Music/NgheNhac, pending0 |
|8Offline |PASS tắt WiFi/mobile, position tăng tại launcher, notification |

## Build/test cuối
- Normal clean: assembleDebug, assembleDebugAndroidTest, testDebugUnitTest, lintDebug PASS.
- Opt-in clean và bản cuối: cùng checks PASS. Unit **47/47**,0fail/skip.
- Normal instrumentation **8/8**: disabled runtime,3download/output/offline,3conversion,1mapping.
- Opt-in instrumentation **8/8**:6resolver (gồm live page),1mapping,1YouTube capability generation.
- Opt-in file/offline bổ sung **3/3**. Có test chạy cả hai cấu hình; không cộng thành số ca độc lập.
- Lint clean cuối0 errors/5 warnings: guideline landscape, hai WebViewJS, merge-root, nested weights. Lượt incremental trước11 warnings có thêm metadata version mới AGP/lifecycle/Room/Fragment; clean offline không có cache metadata ấy. Đây không phải sáu lỗi source được sửa. Không nâng version/suppress hàng loạt. UsableSpace giữ annotation cũ đúng phương thức check.
- zipalign16 KB và138ELFalignment PASS; x86_64runtime PASS, ARM64runtime NOT_TESTED.

## Lỗi có mục tiêu
| Ca | Bằng chứng/trạng thái |
|---|---|
|URL sai/host giả/private/đổi path/HTTP/userinfo/query |PASS unit reject trước HTTP |
|Nguồn ngoài authorization/canonical scope |PASS request/descriptor guard, Python không được gọi |
|Descriptor thiếu/sai identity/generation/header |PASS instrumentation |
|Hủy trước start, giữa transport; late result |PASS transport điều khiển, không success/handoff |
|Timeout, initialization failure |PASS fault injection; không phá binary Python thật |
|Extraction exception |PASS JSON hỏng trong Python Android trả mã an toàn |
|File stage lỗi/decoder/cancel conversion |PASS3test cũ, bốn định dạng thật |
|File đã tải biến mất |PASS journal in-memory riêng, không xóa file cá nhân |
|Đổi video đang kiểm capability |PASS test Player thật, không tái dùng state bài trước |
|Live HTTP timeout/revoked permissions/storage full/DNS race |NOT_TESTED cưỡng bức |

## Smoke và dữ liệu
SoundCloud Widget có PLAY_PROGRESS/PAUSE thật; mapping hiện Đã tải. YouTube mẫu IFrame có playing thật, không Data API search mới. Local MP3/offline/Mini/Download Manager tiếp tục hoạt động. Bản debug thường phát file CCC dù không Python.

Room 3/integrity ok. Baseline hashes: Favorite1/1, playlist2/2, entries22/22, cover1/1, savedlink1/1, downloads9/9, history8/8, events74/74. Có thêm CCCfile/job và listening event thực. Không tạo lịch sử giả hoặc destructive migration.

## Các lần sửa/kiểm lại
- Plugin Android library khai báo version lặp: sửa cấu hình, không hạ AGP.
- Redirect CCC mirror ban đầu bị từ chối: scope mirror official/cùng path, Android tải lại thành công.
- Assertion attribution dùng chuỗi JSON serialized bị escape slash: đọc trường JSON, test lại đạt.
- Script chọn sai nhãn video mẫu/thiếu một lần Back: sửa harness theo resource/explicit Main, không sửa player.
- Không chụp được frame progress riêng trước khi download kết thúc; bỏ ảnh gắn nhãn sai. Sáu ảnh chính phản ánh bước đã đạt, không mockup.

Headless Emulator/no-audio: xác nhận codec, pipeline, state/position và provider events; không tuyên bố đã nghe loa vật lý hoặc thử điện thoại thật.
