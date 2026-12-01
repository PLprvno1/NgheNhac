# TASK 09E – Final Download System Integration
Ngày 30/11/2026, Asia/Bangkok. Project F:\NgheNhac.

## Kết quả bàn giao
**Đã hoàn thiện phần tích hợp hệ thống tải và debug demo; YouTube Direct PASS thực tế, SoundCloud download vẫn BLOCKED.**

Đã đọc báo cáo09A–09D, source tool Windows và đối chiếu phương thức SoundCloud chính thức. Không dành toàn bộ task cho SoundCloud hoặc dùng thành công YouTube để tính SoundCloud PASS.

| Hạng mục | Trạng thái |
|---|---|
| Video hiện tại → YouTube Resolver → MP3 mới → MediaStore | PASS, hai video mới chưa có lúc bắt đầu |
| Hủy → refresh nguồn hết hạn → retry cùng job | PASS live và controlled race tests |
| Chống trùng job/output, đồng bộ Player/Manager/library | PASS; nội dung byte-identical dedup có test riêng |
| Local/offline/background/screen-off/mini/notification | PASS trên MP3 YouTube mới |
| SoundCloud online/current playlist track | PASS hồi quy |
| SoundCloud original → MP3 | BLOCKED HTTP401,0file mới |
| HTTPS retry sau mất RAM và xử lý lỗi | PASS controlled pipeline tests; không tuyên bố tải HTTPS live mới |
| Metadata/ảnh nhúng và MP3 gốc giữ byte | PASS regression có kiểm soát |
| Demo mặc định và bản gọn không Python | PASS build/runtime |
| Room/data/snapshot | PASS integrity/schema; bảo toàn primary keys |

## Output thật
Nguồn là các bản ghi Open Well-Tempered Clavier của Kimiko Ishizaka/OpenGoldberg được phát hành CC0. [Trang dự án](https://welltemperedclavier.org/preludes-and-fugues.html) liên kết các video; [trang album chính chủ](https://kimikoishizaka.bandcamp.com/album/bach-well-tempered-clavier-book-1) công bố CC0. Các trang này chỉ làm chứng cứ nhận dạng/quyền bản ghi; không tải audio từ website khác. Không suy giấy phép bản ghi thành sự chấp thuận riêng của YouTube cho extractor.

| Video | Output mới | Thời lượng |
|---|---|---|
| 87FGM0_3QZE – Prelude1 BWV846 | 3.914.194 byte, MP3192kbps |163.082ms |
| lGvl_94Bb_M – Fugue1 BWV846 |2.796.386 byte, MP3192kbps |116.506ms |

Cả hai lưu Music/NgheNhac/, audio/mpeg, is_pending=0. Mỗi job attempts2: lượt đầu hủy có chủ đích, lượt sau resolve mới rồi tải/conversion thành công. Không tải lại video09C làm phép thử mới. Không mapping/CCC/Wikimedia/file cũ làm nguồn thay thế. Full metadata, tên file và SHA256 trong logs/live-outputs.json.

Lượt cuối Fugue: nút Player đổi Đã tải sau hoàn tất ở Manager; bấm khi offline mở native player; Home position2249→3450ms, screen-off3729→4842ms; mini và notification tồn tại. Ảnh là ảnh thiết bị thật, một số chụp tại chuyển cảnh nên không phải ảnh quảng bá giao diện.

## Thay đổi chính
- Journal dùng chung, local-first và kiểm file tồn tại trước trạng thái hoàn tất.
- Retry canonical identity, refresh nonce chống kết quả trễ, deadline40s và skip queued request đã timeout.
- Stable HTTPS sidecar riêng không chứa signed locator; lỗi mạng/timeout/storage/conversion ngắn gọn tiếng Việt.
- SHA256 dedup trước publication, giữ metadata/ảnh nhúng được hỗ trợ và filename UTF-8 hợp lệ.
- Demo mặc định không cần nhiều flags; fallback một switch. Hai thư mục build tách biệt, dependency profile input cho dex. Python vẫn lazy.
- Không đổi schema, UI XML xanh đen, native playback engine/C++ encoder/minSdk/AGP/Media3.

## Build, RAM và kiểm thử
- Demo và standard:61/61unit,0fail/error/skip mỗi profile; lint0errors/5warnings.
- Bộ cuối demo12/12instrumentation PASS; standard3/3 PASS. Hai live download riêng1/1 mỗi lượt. SoundCloud/playlist/guard tests và các lượt sửa được mô tả riêng, không cộng lặp thành số ca độc lập.
- APK demo54.750.399 byte (52,21MiB); standard12.738.580 byte (12,15MiB),0Python entries.
- PSS demo trước/sau gọi Python76.543→113.121KiB (74,75→110,47MiB); standard76.101→75.485KiB. Mẫu nhẹ, không peak/benchmark.
- Cấu hình và cách chạy: [FINAL_BUILD_CONFIGURATION](FINAL_BUILD_CONFIGURATION.md).

## Dữ liệu
Room3, integrity ok, SQL schema không đổi. Mọi primary key cũ còn nguyên. Local24→26, download13→15;24local và12/13download cũ giữ nguyên từng hàng. Job cũ đang DOWNLOADING lúc baseline được recovery đánh FAILED/interrupted, không bị xóa. Listening history11→13, events85→92; một event cũ đang mở được đóng INTERRUPTED. Favorite/playlist/entries/cover/saved link giữ nguyên. Snapshot XML hợp lệ, cập nhật theo playback kiểm thử. Không reset database; không fixture metadata còn trong owner library.

## Sự cố đã xử lý và giới hạn
Giữ log lỗi cleanup test metadata (xóa lần hai sau khi fixture đã bị xóa), D8 incremental profile cache và app/test APK khác profile. Đã sửa và kiểm lại; không tính chúng là PASS. Emulator từng ngắt kết nối, khởi động lại cùng userdata với RAM2GiB; kiểm tra cuối sau restart đạt.

SoundCloud The Following vẫn original401. Không có credentials/scope tải chính thức phù hợp với cấu hình/ngân sách hiện có; nghe Widget được giữ và có lý do unavailable. Xem [SOUNDCLOUD_FINAL_REVIEW](SOUNDCLOUD_FINAL_REVIEW.md).

Bàn giao bản demo trên Pixel_4/user0; không ZIP/release/AAB/commit/push/chi phí/task tiếp theo. Chi tiết tại [TEST_RESULTS](TEST_RESULTS.md), [DOWNLOAD_SYSTEM_REVIEW](DOWNLOAD_SYSTEM_REVIEW.md), [DOWNLOAD_RECOVERY](DOWNLOAD_RECOVERY.md), [METADATA_AND_ARTWORK](METADATA_AND_ARTWORK.md), [KNOWN_LIMITATIONS](KNOWN_LIMITATIONS.md), [USER_ACTION_REQUIRED](USER_ACTION_REQUIRED.md).
