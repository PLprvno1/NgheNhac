# Ma trận capability tải – TASK 15A

| Trường hợp SoundCloud | Phát online (TASK 15) | Tải (TASK 15A) | Thông báo / hành vi |
|---|---|---|---|
| Có ánh xạ đã xác minh tới MP3 chính thức của nghệ sĩ (6 bài Scott Buckley) | Native AAC HLS (Demo) | **Có**, MP3 gốc 320 kbps từ scottbuckley.com.au, giữ nguyên từng byte | "Tải được từ nguồn có giấy phép"; hộp xác nhận nêu "nguồn chính thức của nghệ sĩ, không phải máy chủ SoundCloud" |
| Có ánh xạ tới kho có giấy phép (Open Goldberg → Free Music Archive, CC0) | Như trên | **Có** | "kho nhạc có giấy phép" |
| Uploader tắt tải trên SoundCloud, không có ánh xạ (Effervescence, bản reupload…) | Native (nếu ALLOW) | **Không** | "Người đăng chưa bật tải file gốc cho bài này." |
| Uploader bật tải nhưng file gốc yêu cầu đăng nhập (The Following) | Native | **Không** (BLOCKED, thiếu xác thực hợp lệ) | "SoundCloud yêu cầu đăng nhập để tải file gốc. Ứng dụng chưa hỗ trợ phương thức xác thực này." |
| Hết lượt tải do uploader giới hạn | – | **Không** | "Bài này đã hết lượt tải được cho phép." |
| Standard (không có Python) và không có ánh xạ | Widget | **Không** | "Bài này chưa có nguồn tải được xác minh. Nghe trực tuyến trên SoundCloud không đồng nghĩa với quyền lưu bài về máy." |
| Playlist / set | Widget | **Không** | "Chỉ tải được từng bài, không tải cả playlist hoặc album." |
| Lỗi mạng hoặc timeout khi kiểm tra nguồn | – | Tạm thời không | "Không kiểm tra được nguồn tải. Kiểm tra mạng rồi thử lại." |
| Đã tải xong | Local-first: phát file | Không tải lại (dedup) | "Đã tải trước đó" → Mở bài đã tải |
| Đang tải | – | – | Chuyển sang Download Manager |
| Lần tải trước lỗi | – | Thử lại được | "Lần tải trước bị lỗi. Bạn có thể thử tải lại." |
| SNIP (nghe thử) / BLOCK | Không phát native | **Không** | Không bao giờ lấy HLS để lưu |

## Định dạng
| Đầu vào | Xử lý | Kết quả |
|---|---|---|
| MP3 hợp lệ (mọi nguồn catalog SoundCloud hiện có) | Giữ nguyên, SHA-1 ghim | MP3 gốc, Music/NgheNhac/ |
| AAC/M4A/OGG/FLAC/WAV (nguồn khác) | MediaExtractor + MediaCodec + LAME 192 kbps (pipeline TASK 15) | MP3 |
| AAC HLS của SoundCloud | **Không lưu** | – |
