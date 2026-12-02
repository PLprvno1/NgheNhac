# Download capability matrix
02/12/2026. PASS kỹ thuật không cấp quyền tải mọi nội dung.

| Nguồn / khả năng | Demo | Standard | TASK13 evidence |
|---|---|---|---|
| HTTPS file ổn định, nguồn cho phép | PASS cho nguồn thử | Có cùng pipeline; offline file mới PASS | Tải mới CC0 trên Android; không backend/Python |
| File/content URI chuyển đổi | PASS bộ codec thử | Cùng pipeline, metadata/failure tests | WAV/AAC/FLAC/Vorbis chạy lại, MP3 giữ byte |
| YouTube Direct Resolver | Giữ cấu hình đã kiểm chứng TASK09C | Không đóng gói Python/direct flag tắt | NOT_TESTED tải live mới YouTube trong TASK13; unit/nonce/deadline và local-first chạy mới |
| SoundCloud original download | BLOCKED khi chưa có phương thức/quyền phù hợp | Direct resolver tắt | Không thử credential/bypass/stream fallback, không dùng HTTPS khác để báo SoundCloud PASS |
| Mapping legacy của 07B/09B | Giữ tương thích nguồn độc lập | Giữ tương thích | Không tính là direct YouTube/SoundCloud |
| Local-first output đã có | PASS, Python không khởi tạo | PASS, không cần Python module | File TASK13 mới + entry YouTube đã tải được test offline riêng |
| HLS/DASH/DRM/account login | Không mở rộng | Không mở rộng | NOT_SUPPORTED / không có phép thử bypass |
| Cancel/retry/duplicate | PASS trường hợp thử | PASS kiểm hồi quy | Lượt tải mới attempts2 sau cancel, double retry/start không tạo job/file mới |
| Process death | PASS fixture DOWNLOADING | Cùng recovery code | Kill process thật giữa transfer, persistent fixture DB riêng |
| Corruption/missing/restore | PASS | PASS | Cùng-byte corruption, missing URI, repair, TrackKey correction |

## Nguồn tải mới được chọn
1. [Chopin Nocturne No.2 — Peter Johnston](https://commons.wikimedia.org/wiki/File:Chopin_Nocturne_No._2_in_E_Flat_Major,_Op._9.ogg): Commons ghi CC0; input2.193.822byte. Lượt đầu tạo MP3 mới, nhưng assertion background đọc UI projection bị FAIL; không coi toàn lượt PASS.
2. [Chopin.Nocturne.Es-Dur.opus.9.2 — Membeth](https://commons.wikimedia.org/wiki/File:Chopin.Nocturne.Es-Dur.opus.9.2.ogg): own work, CC0; input4.260.399byte. Lượt mới thứ hai PASS toàn chuỗi. Output5.749.748byte,239.569ms,MP3 192kbps/44100Hz/stereo.

Trang nguồn được đọc ngày02/12/2026. Đây là phép thử HTTPS có quyền, không thay thế kiểm chứng downloader của nền tảng khác. Nguồn Vorbis bitrate thấp hơn192kbps; encode192 không tạo thêm chất lượng nguồn. Artist/artwork không có trong tag nguồn thử thì không tự bịa tag.
