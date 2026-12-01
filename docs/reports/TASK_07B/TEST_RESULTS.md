# Kết quả kiểm thử

| Phép thử | Kết quả |
|---|---|
| WAV → MP3 | PASS · 72769 byte, 3030 ms |
| M4A/AAC → MP3 | PASS · 73404 byte, 3056 ms |
| FLAC → MP3 | PASS · 72779 byte, 3030 ms |
| Ogg Vorbis → MP3 | PASS · 72777 byte, 3030 ms |
| Định dạng file test | PASS · MediaExtractor xác nhận audio/mpeg, 44100 Hz, 2 kênh ở cả bốn file |
| Input sai hoặc rỗng | PASS · Trả lỗi định dạng trước khi ghi dữ liệu MP3 |
| Hủy giữa quá trình encode | PASS · Cancellation tại timestamp PCM thực, nguồn giữ nguyên |
| Tiến độ chuyển mã và rời màn | PASS · Ảnh Download Manager ở 59% từ timestamp encode thật. Room ghi CONVERTING trước khi về Home, sau đó COMPLETED tại launcher, Prelude 2576306 byte |
| Tệp thiết bị và bản xuất | PASS · WAV gốc 31752132 byte vẫn nằm trong Music. MP3 4320929 byte mở từ thư viện, thông tin hiển thị 44100 Hz, 2 kênh và 192 kbps |
| Nút Tải MP3 trên YouTube có quyền | PASS · Đúng video vxZL0Fizx-E; Wikimedia Ogg đã pin → MP3 Android. MediaStore có bản 2783819 byte, 115,983667 giây. FFprobe xác nhận 192000 bit/s, 44100 Hz stereo và tag Kimiko Ishizaka |
| Nút Tải MP3 trên SoundCloud có quyền | PASS · Widget nhận mục Variatio 7, lưu 3490627 byte từ FMA. File công bố đồng nhất byte với MP3 gốc. Mở qua chính nút Đã tải |
| Đổi video | PASS · Instrumentation đổi sang ID video hoạt họa khác, capability chuyển sang Không khả dụng rồi về đúng Đã tải khi trở lại |
| Phát offline, nền và Audio Tools | PASS · Tắt kết nối, mở Fugue vừa chuyển, vẫn PLAYING trên Android Home với thông báo MediaSession. Equalizer đọc 5 band và Room v3 ghi một Listening Event 6585 ms |
| Build và migration | PASS · 35/35 unit test, 5/5 instrumentation, lint 0 lỗi và 14 cảnh báo. Migration 2 → 3 vẫn giữ dữ liệu |
| 16 KB, build arm64 | PASS tĩnh · 4 ELF đúng ABI, p_align 0x4000, APK qua zipalign |
| ARM runtime và runtime trang 16 KB | NOT_TESTED · Pixel_4 báo trang 4096 và đang chạy x86_64 |
| Tải trực tiếp từ IFrame/Widget | BLOCKED · Hai đường thử dùng file công khai độc lập |

Bản debug TASK 07A 13231847 byte. Bản build hiện tại 13241197 byte, tăng 9350 byte theo hai APK đã đo. Bốn binary native chứa 553720 byte. Room vẫn là schema 3 và không có adb reverse.

