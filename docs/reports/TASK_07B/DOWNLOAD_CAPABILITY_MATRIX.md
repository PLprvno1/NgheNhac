# Ma trận khả năng

| Khả năng | Kết quả |
|---|---|
| MPEG Audio Layer III từ WAV, AAC/M4A, FLAC, Ogg/Vorbis | PASS trên Pixel_4 |
| Native runtime | PASS x86_64, arm64-v8a PASS build và NOT_TESTED runtime |
| Tool Windows | PARTIAL, port nghiệp vụ lấy input đã xác minh, encode 192, hủy và công bố |
| yt-dlp Android | NOT_TESTED, không cần cho HTTP file độc lập |
| Nút YouTube với đúng video OpenGoldberg | PASS cho tải Ogg CC0 từ Wikimedia và encode MP3 |
| Nút SoundCloud với đúng permalink Open Goldberg | PASS cho tải MP3 CC0 độc lập từ Free Music Archive |
| Tải stream trực tiếp YouTube/SoundCloud | BLOCKED |
| Video/track không có mapping hoặc file quan sát không khớp checksum | AUTHORIZATION_REQUIRED hoặc FAILED, không công bố file |
| MediaStore offline | PASS |
| APK là Android native, không có PC runtime | PASS |

