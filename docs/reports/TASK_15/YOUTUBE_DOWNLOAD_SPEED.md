# Tối ưu tốc độ tải YouTube → MP3 (yêu cầu bổ sung sau TASK 15)

## Nguyên nhân
`AudioDownloadClient` tải URL audio googlevideo bằng **một GET duy nhất cho cả file**. Với định dạng adaptive (DASH audio), googlevideo giới hạn kiểu request này ở khoảng tốc độ phát, còn request có header `Range` được phục vụ ở tốc độ đường truyền. yt-dlp cũng vì vậy mà đặt `downloader_options.http_chunk_size = 10 MiB` cho định dạng https của YouTube (`extractor/youtube/_video.py`, `CHUNK_SIZE = 10 << 20`).

## Đo trên laptop, live (`logs/youtube-range-speed.jsonl`)

| Video | Kích thước | Một GET | Range 10 MiB |
|---|---|---|---|
| vxZL0Fizx-E (CC0, fixture TASK 09C) | 0,7 MB | **11 KiB/s**, 42,7 s vẫn chưa xong | **4.421 KiB/s**, 0,2 s, đủ byte |
| kJQP7kiw5Fk | 1,7 MB | **12 KiB/s** | **8.264 KiB/s**, 0,2 s, đủ byte |

Một bài 4 phút ở tốc độ ~12 KiB/s mất khoảng 2–3 phút chỉ cho bước tải. Với Range, bước tải mất dưới 1 giây.

## Thay đổi
- `AudioDownloadClient.downloadChunked`: chỉ áp dụng cho nguồn `YTDLP_YOUTUBE:`. Tải tuần tự các khối `Range: bytes=a-b` 10 MiB vào cùng file stage.
- Mỗi khối kiểm tra `206` và `Content-Range` (vị trí bắt đầu và tổng kích thước phải khớp). Mỗi lần redirect vẫn đi qua `YouTubeDirectDescriptor.redirect` và `DownloadNetworkPolicy.publicEndpoint`.
- Các giới hạn cũ được giữ nguyên: `MAX_BYTES`, kiểm tra dung lượng trống, hủy tải, kiểm tra MIME, và kiểm tra đủ byte ở cuối.
- Nếu server bỏ qua Range và trả 200, khối đầu được tải như cũ.
- Khi đứt giữa khối, tải tiếp từ byte cuối đã ghi, tối đa 2 lần.
- Không đổi resolver, định dạng chọn, converter MP3, SoundCloud hay CCC.
- Unit test mới: `YouTubeChunkedDownloadTest` (3 test). Unit test cả hai profile: **76/76 PASS**.

## Đo trên Pixel_4 (emulator, live) – `Task15YouTubeDownloadSpeedTest`
Đường chạy thật: Python resolver → `registerYouTubeDirect` → `DownloadRepository.start` → tải theo khối Range → MP3. Video kJQP7kiw5Fk (4:42). Log trong `logs/logcat-youtube-speed.txt` và `logs/instrument-youtube-speed.txt`. Kết quả **PASS**.

| Giai đoạn | Thời gian |
|---|---|
| Resolve (Python/yt-dlp) | 4,2 s |
| So sánh: một GET không Range trong 10 s | 104 KB → **9 KiB/s** (với ~1,7 MB cần khoảng 3 phút) |
| CONNECTING → DOWNLOADING → CONVERTING (tải bằng Range, HTTP 206) | **1,1 s** (riêng bước tải 0,3 s) |
| CONVERTING → SAVING (MediaCodec + LAME, MP3 6,76 MB) | **18,0 s** |
| Tổng job đến COMPLETED | 19,4 s |

Bản tải thử đã được xóa (`deleted=true`). Room trước và sau giống hệt nhau, `integrity_check=ok` (`logs/room-before-download-test.json`, `logs/room-after-download-test.json`).

## Tối ưu chuyển MP3 (yêu cầu tiếp theo)
Log profile chỉ có ở bản debug: `AudioConverter: profile ...`. Cùng video kJQP7kiw5Fk (4:42), Pixel_4 emulator:

| Phiên bản | Tổng chuyển đổi | LAME (native) | Đổi PCM (Java) | Còn lại (MediaCodec decode, I/O) |
|---|---|---|---|---|
| Gốc (`logs/logcat-convert-profile-before.txt`) | **18.834 ms** | 4.261 ms | 4.451 ms | ~10,1 s |
| Bulk PCM, ghi có buffer, vòng decode không chờ thừa (`logs/logcat-convert-after.txt`) | 13.834 ms | 3.821 ms | **116 ms** | ~9,9 s |
| Thêm pipeline: decode và LAME chạy song song (`logs/logcat-convert-pipelined.txt`, hai lần) | **9.689 / 9.539 ms** | 3.726 ms (chạy song song) | 110 ms | ~9,5 s (bước ngắn nhất có thể) |

Tổng job (tải + chuyển + lưu) giảm từ **19,4–19,9 s xuống 10,8–11,2 s**.

**Output không đổi:** A/B với `AudioConverter` gốc (build từ git HEAD, `logs/logcat-convert-original-ab.txt`) và các bản tối ưu đều cho MP3 6.759.787 byte, 281.652 ms, **SHA-256 `5c10ae40…3393a` trùng từng byte**.

Thay đổi trong `AudioConverter` và `Mp3Encoder`:
- Copy PCM 16-bit theo khối bằng `asShortBuffer().get`; các định dạng khác vẫn dùng vòng cũ.
- `BufferedOutputStream` 256 KB, gọi `flush()` trước `fsync`.
- Vòng decode nạp hết input buffer đang trống và lấy hết output sẵn có với timeout 0; chỉ chờ 10 ms khi cả vòng không có tiến triển. Phát hiện treo 15 s vẫn giữ.
- Pipeline: pool 6 khối mẫu, một luồng `mp3-encoder` encode theo đúng thứ tự và là luồng duy nhất ghi file. Lỗi encoder được chuyển về luồng decode. Hủy được kiểm tra khi chờ khối trống. Luồng encoder luôn được `join` trước khi giải phóng LAME native, kể cả khi lỗi hoặc bị hủy.
- `Mp3Encoder.write(short[], int, OutputStream)` và `blockSize()`. LAME, bitrate 192 kbps và `quality=3` giữ nguyên, không cần NDK.

## Hồi quy instrumentation toàn bộ (A/B với baseline `32f55a3`)
Bộ đầy đủ có 100 test (90 ở baseline cộng 10 test mới của TASK 15, các test live bị skip nếu không bật tham số). Baseline được build trong worktree riêng (`D:\t15b`, đã xóa) với cùng thay đổi Chaquopy 3.12 của người dùng.

| Lượt | Lỗi | So với baseline |
|---|---|---|
| Baseline Demo `32f55a3` (`logs/instrument-full-baseline-32f55a3.txt`) | 17 | – |
| Demo sau thay đổi, lần 1 (`logs/instrument-full-demo.txt`) | 16 | tập con của baseline |
| Demo cuối, có sửa restore (`logs/instrument-full-demo-final.txt`) | 16 | tập con của baseline, **0 lỗi mới** |
| Standard cuối (`logs/instrument-full-standard-final.txt`, `-e standardBuild true`) | 15 | 14 trùng baseline. Lỗi còn lại `Task09EStandardPlaybackTest` dừng ở `assertNotNull(row)` vì cần bản tải `YTDLP_YOUTUBE:lGvl_94Bb_M` từ máy cũ (fixture không tồn tại; trên Demo test này bị skip) |

Các lỗi có sẵn từ trước đều do fixture của máy cũ, bước host phải kill process, hoặc "fresh output". Riêng `pythonIsLazy` ở baseline báo `expected 3.13.16 but was 3.12.15`, do thay đổi Chaquopy 3.12 sẵn có trong working tree. Report TASK 14 ghi "10/10" là chạy bộ con được chọn, không phải toàn bộ suite.

**Regression của TASK 15 đã tìm thấy và sửa:** snapshot chứa bài SoundCloud bị `prepare()` ngay khi service khởi động, làm resolve stream, khởi động Python và truy cập mạng khi người dùng chưa bấm phát. Đã sửa: item stream được khôi phục ở trạng thái IDLE, chỉ prepare khi người dùng phát.

## Còn lại
- Phần lớn thời gian còn lại là MediaCodec giải mã AAC trên emulator (~9,5 s / 4:42). Chưa đo trên thiết bị thật, nơi decoder thường nhanh hơn nhiều.
- Định dạng nhận được hiện là itag 139 (m4a ~48 kbps), vì các định dạng tốt hơn cần giải "n challenge" bằng JS runtime mà resolver chủ động không làm (TASK 09C). Đây là vấn đề chất lượng âm thanh, không phải tốc độ.
- Nếu bước chậm thực tế là chuyển MP3 (MediaCodec + LAME) chứ không phải bước tải, cần đo riêng trên thiết bị.
