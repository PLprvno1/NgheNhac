# Kết quả thực nghiệm stream – TASK 15

Phân loại: **live** là mạng thật trên host hoặc Pixel_4; **controlled** là lỗi được tạo có chủ đích; **emulator** là AVD Pixel_4 (Android 17, x86_64), không phải thiết bị thật.
Log không chứa client id, chữ ký, cookie hay URL ký đầy đủ. URL chỉ được ghi đến phần path, hoặc thay phần query bằng độ dài.

## Bộ track

| Track | Permalink | Quyền | Kết quả kỳ vọng |
|---|---|---|---|
| Hiraeth (CC-BY), Scott Buckley | `/scottbuckley/hiraeth-cc-by` | public, `policy=ALLOW`, license `cc-by` | full track |
| The Following, 80M | `/the80m/the-following` | public, `ALLOW`, all-rights-reserved, uploader bật tải | full stream (download gốc vẫn 401 theo TASK 09E) |
| Aphelion / Convergence / Phoenix / Starfire / Unraveling (CC-BY) | `/scottbuckley/...-cc-by` | public, CC-BY | full track (queue dài) |
| Shape of You, Ed Sheeran | `/edsheeran/shape-of-you` | `policy=SNIP` | preview, không được phát native |
| Shake It Off, Taylor Swift | `/taylorswiftofficial/shake-it-off` | `policy=BLOCK` | blocked |

## E1 – yt-dlp 2026.11.23, host, live (`logs/host-hls-probe.json`)
- Hai track ALLOW trả về đúng hai format: `hls_aac_160k` và `hls_aac_96k` (`mp4a.40.2`, m3u8_native). Không có progressive MP3 hay Opus. Kết quả này khớp với việc SoundCloud chuyển sang AAC HLS.
- Manifest: HTTP 200, `application/vnd.apple.mpegurl`, `#EXT-X-PLAYLIST-TYPE:VOD`, `#EXT-X-ENDLIST`, có `#EXT-X-MAP`, không có `#EXT-X-KEY` (không mã hóa).
- Tổng EXTINF là 346,2 s (Hiraeth, metadata 346,244 s) và 397,2 s (The Following, metadata 397,175 s). Như vậy đây là **full track**, không phải preview 30 s.
- Init segment `ftyp iso5` (884 B) và segment 0 `styp msdh` (~202 KB) đều trả 200 `audio/mp4`. Container là fMP4/CMAF.
- URL playlist và mọi segment là URL CloudFront tuyệt đối trên `playback.media-streaming.soundcloud.cloud`, có query `expires`, `Policy`, `Signature`, `Key-Pair-Id`. **Hết hạn sau khoảng 7.540–7.600 s (~2 giờ)** kể từ lúc resolve.
- Thời gian resolve trên host là 3,1–5,2 s, phần lớn dùng để tải trang chủ và JS asset (~2,9 MB) để đọc client id công khai.

## E2 – Resolver TASK 15 trên host (`logs/host-stream-resolver.jsonl`)

| Track | Kết quả | Ghi chú |
|---|---|---|
| Hiraeth | CANDIDATE `hls_aac_160k`, `expires_at_ms` có | 5 request: PUBLIC_PAGE, PUBLIC_JS_CLIENT_ID, TRACK_METADATA, 2×HLS_TRANSCODING |
| The Following (lần 1) | BLOCKED `OTHER_API_REJECTED` | upstream thử endpoint `/tracks/{id}/download` vì uploader bật tải, bị allowlist chặn |
| The Following (sau khi sửa) | CANDIDATE | stream không bao giờ gọi download gốc (`downloadable=False` khi chuyển cho upstream) |
| Shape of You | `PREVIEW_ONLY` (`duration_ms=30000`, `full_duration_ms=233744`) | chặn ngay ở metadata |
| Shake It Off | `BLOCKED` | `policy=BLOCK` |
| Permalink không tồn tại | `NOT_FOUND` (HTTP 404) | |
| `/discover/sets` | `INVALID_TRACK_PERMALINK` | không gửi request |

## E3 – Official API khi không có credentials (`logs/official-api-unauthenticated.txt`)
`api.soundcloud.com/resolve`, `/tracks/{urn}` và `/tracks/{urn}/streams` đều trả **HTTP 429 "Rate Limit Exceeded"** khi không có OAuth token. Thử nghiệm không retry và không dùng credentials của ứng dụng nào. Phương án A không chạy được nếu NgheNhac chưa có client đã đăng ký (xem USER_ACTION_REQUIRED).

## E4 – Media3 trên Pixel_4, live
Không cần control HLS khác vì E4 đã phát chính stream SoundCloud. Các control test HTTP và AAC/Opus cục bộ của TASK 04B/04C vẫn có trong debug source set.

| Ca | Kết quả | Bằng chứng |
|---|---|---|
| Chia sẻ link Hiraeth → native | PASS. Resolve 9 s (gồm khởi động Python lần đầu), PLAYING sau 1,3 s nữa, MediaSession `PLAYING position=16083 buffered=70008` | `screenshots/01-soundcloud-native-full-player.png` (00:24 / 05:46) |
| Lần chạy đầu | **FAIL được tái hiện**: resolve OK nhưng không phát. Nguyên nhân: Activity mở link không giữ MediaController nên lệnh bị bỏ. Đã sửa bằng `playNativeItems` mượn controller tạm thời. | logcat ghi `resolved` nhưng không có `playing=true` |
| Về Home và tắt màn hình (`mWakefulness=Asleep`) | PASS. Position 46,1 → 76,5 → 107,0 → 136,2 s sau mỗi ~30 s, buffered tăng tương ứng | `logs/screen-off-hiraeth.jsonl` |
| Duration, seek, Next | PASS. Duration 346.244 ms, tăng 5.004 ms trong 5 s, seek đến 300.003 ms vẫn phát, Next sang Aphelion (422.296 ms) | `logs/logcat-task15-live.txt` |
| Preview trong queue | PASS. `PREVIEW_ONLY` được nhận ở resolver, ExoPlayer bỏ qua và chuyển sang Hiraeth đang phát | như trên |
| 403 CDN (controlled: chữ ký bị làm hỏng trong cache) | PASS. `ERROR_CODE_IO_BAD_HTTP_STATUS http=403`, `re-prepare attempt=1`, resolve lại và phát | như trên |
| Đổi queue liên tiếp (stale) | PASS. Bài mới (Phoenix) được giữ, bài cũ không ghi đè | như trên |
| Preflight bị hủy | PASS. Resolve vẫn xong ngầm nhưng callback không chạy | như trên |
| Snapshot | PASS. Có permalink, không có `media-streaming`, `Signature`, `Policy=` hay `client_id` | như trên |
