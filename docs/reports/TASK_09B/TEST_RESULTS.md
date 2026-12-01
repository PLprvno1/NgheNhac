# Kiểm thử
## Kết quả cuối
| Ca | Trạng thái |
|---|---|
|Opt-in assembleDebug/assembleDebugAndroidTest/unit/lint |PASS |
|Debug thường assembleDebug/unit/lint |PASS |
|Unit |50/50, không failure/skip |
|Fresh YouTube→MP3 E2E |PASS,35,131 giây |
|Đã tải→native khi IFrame offline |PASS,7,338 giây; không tạo job mới |
|Lint |0errors/5warnings |
|Owner Room/integrity/snapshot |PASS, schema3,11 bảng và snapshot giữ hash |

Fresh E2E chạy trên Android user10 riêng. Assert chưa có row sourceKey trước test; kiểm actual IFrame current URL và playing; thử stale sheet/đổi video; xác nhận tải thật; chờ fileCOMPLETED mới tính đạt. Input pin checksum, output đọc MIME/bitrate từ file thật, query MediaStore path/size/pending. Sau đó tắt WiFi/mobile, mở qua OfflineMusicActivity vào native Player, về launcher và đo position tăng/notification.

Reuse test riêng chứng minh file đã tải vẫn mở native khi IFrame không thể tải vì mất mạng. Không dùng ca reuse để thay bằng chứng fresh download. User10 có đúng1download row, sourceKeyYOUTUBE:vxZL0Fizx-E.

Không gọi CCC; không tải SoundCloud; không dùng sine/fixture để thay nguồn YouTube. Không stress hoặc chạy toàn bộ các TASK.

## Các vấn đề đã gặp và xử lý
- Test nhấn Next khi sheet còn che Player hoặc chưa trả focus: sửa harness đóng sheet, đợi focus/identity thật.
- READY ban đầu chưa bảo đảm IFrame đã cue đúng item: test đợi getVideoUrl khớp.
- Test Play một lần quá sớm: dùng thao tác Play/API playback hợp lệ; lượt cuối có playing thật, không fake event.
- Xác minh URL lần hai khi sheet đã làm IFrame unload: sửa thiết kế giữ snapshot đã xác minh, guard generation/lifecycle khi confirm. Giữ nguyên foreground policy.
- Test mở DownloadManager ngay trước callback xác minh xong: đợi handoff tạo row. Không bỏ guard để làm test qua.
- Sheet được tạo bất đồng bộ: test đợi view thực xuất hiện.

Các lần FAIL/timeout trước đều được lưu tóm tắt trong logs; không tính PASS khi chưa có file. Lượt cuối có file mới và offline playback thực.

## Chưa thử
Điện thoại/ARM runtime, nguồn YouTube khác chưa mapping, live network timeout/403/hết dung lượng/thu hồi quyền cưỡng bức, UI mọi orientation/font trong TASK 09B, TalkBack/loa vật lý. Headless Emulator xác nhận pipeline/state/file/position, không nghe loa.
