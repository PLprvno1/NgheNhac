# Kích thước và chi phí runtime
## APK đo thực
| Bản | Bytes | Ghi chú |
|---|---:|---|
| TASK09 artifact baseline |13.275.994|APK có trước TASK09A |
| Debug thường build clean |12.581.326|Không Python assets/JNI |
| Debug opt-in build clean |54.696.427|Hai ABI; runtime và yt-dlp trong APK |

Chênh opt-in với normal clean42.115.101 byte (~40,16 MiB). Không coi baseline→normal giảm kích thước là tối ưu thuật toán: artifact incremental ban đầu có vùng trống. Khi chuyển opt-in/normal, APK incremental từng54.974.086 byte dù đã loại Python entries; đã build clean và kiểm ZIP để không báo số đo sai. Không đổi source/build tool chỉ để giảm kích thước.

## Bộ nhớ
Cùng màn Developer URL Tool, không audio:
- Trước khởi tạo Python: PSS97.646 KB, RSS249.800 KB.
- Sau hàm runtime/import YoutubeDL: PSS136.385 KB, RSS288.832 KB.
- PSS tăng38.739 KB (~37,83 MiB).

Một mẫu Emulator software GPU, không benchmark, leak/stress test hoặc số đo trên điện thoại. Không dùng số này để hứa startup/peak memory. Python lazy giữ chi phí khỏi startup thường nhưng khi đã start không unload CPython trong cùng process.

## Chi phí và phạm vi
Không dịch vụ trả phí, backend, tài khoản mới hoặc API credit Tavily mới. Dependency/runtime open source, có internet tải gói khi build; thử CCC có một file audio hoàn chỉnh khoảng40,22 MiB và request metadata/HEAD. Không tuyên bố không dùng băng thông.

Vì chênh APK/RAM đáng kể, giữ opt-in. Chỉ chạy một extraction đồng thời, metadata response≤2 MiB; audio được stream xuống staging theo block Java, không nạp cả40 MiB vào Python. Không phụ thuộc PC ở runtime.
