# TASK 18B – Performance Benchmark

## Điều kiện đo

- Thiết bị: AVD `Pixel_4` (`emulator-5554`), x86_64, Android 17. Đây là **emulator**, không suy ra mức pin hay hiệu năng của máy thật.
- APK: **debug** (không R8, không baseline profile). Khoảng 50% thời gian main thread lúc khởi động là ART class verification, vốn chỉ có ở bản debug.
- Mỗi số là median của 3 lần chạy, trừ khi ghi khác.
- Before: APK gốc, đo đầu TASK 18B. After: APK cuối, đã gỡ hết instrumentation tạm.
- Dữ liệu: thư viện thật trên AVD (16 bài local). Fixture 1.000/5.000 bài chỉ nằm trong bộ nhớ của test, không ghi vào thư viện.
- Mạng: SoundCloud public qua mạng của emulator, dao động lớn (xem cột ghi chú).

## Bảng Before / After

| Chỉ số | Before | After | Δ | % | Điều kiện / ghi chú |
|---|---:|---:|---:|---:|---|
| Cold start, chưa có phiên → Login (`TotalTime`) | 1666 ms | 1456 ms | −210 ms | −12,6% | `am start -W`, force-stop trước mỗi lần |
| Warm start → Login | 107 ms | 108 ms | +1 | ~0 | Nhiễu |
| Cold start, Guest → Home | 2067 ms | 1980 ms | −87 ms | −4,2% | Phần lớn thời gian là inflate Home và class verification (debug) |
| Warm start, Guest | 122 ms | 127 ms | +5 | ~0 | Nhiễu |
| `Application.onCreate` | ≈370 ms | ≈128 ms | −242 ms | −65% | Log tạm; `FirebaseAuth.getInstance()` (≈245 ms) không còn chạy ở đường Guest/Login |
| SoundCloud chọn bài → PLAYING (process lạnh, chạm 1 s sau khi có kết quả) | 10595 ms | 8097 ms | −2498 ms | −23,6% | Lần đo After khác: 9126 ms. Một lần After bị outlier 15605 ms do mạng |
| SoundCloud chọn bài → PLAYING (chạm 6 s sau khi có kết quả) | 10595 ms¹ | 5981 ms | −4614 ms | −43,5% | Prewarm `client_id` đã xong trước khi chạm |
| Next → PLAYING (SoundCloud) | 634 ms | 736 ms | +102 | — | **Không cải thiện**; nằm trong dao động mạng (536–744 ms qua các lần) |
| Previous → PLAYING | 353 ms | 672 ms | +319 | — | **Không cải thiện**; dao động mạng/cache (537–801 ms) |
| Lượt gọi resolver cho cùng permalink | 7 call / 5 trang | 6 call / 6 trang | trùng → 0 | — | Các resolve đồng thời được gộp vào một call |
| Search SoundCloud lần đầu | ≈4244–4546 ms | 3847 ms | — | — | Một lần đo, phụ thuộc mạng; không tuyên bố cải thiện |
| Search, trang đã cache | 0 ms | 0 ms | 0 | — | Cache đã có từ trước |
| Chuyển scope tài khoản (27 lần) | median 4 ms, max 8 ms | median 4 ms, max 10 ms | 0 | — | Chỉ đo; giữ nguyên cache DB |
| PSS sau 8 UID giả × 3 vòng | +2,2–2,4 MB, 16 fd | +2,2 MB, 16 fd | — | — | Bị chặn trên (2 fd/DB), không rò rỉ |
| RAM idle (PSS) | 111526 KB | 111267 KB | −259 KB | −0,2% | Không có khác biệt đáng kể |
| RAM khi phát local (PSS) | 151371 KB | 151418 KB | +47 KB | ~0 | Không có khác biệt đáng kể |

¹ Before chỉ đo với chạm 1 s; không có prewarm thì thời gian chờ không phụ thuộc lúc chạm.

## Thư viện lớn (median, ms; fixture trong bộ nhớ)

| Thao tác | 1.000 Before → After | % | 5.000 Before → After | % |
|---|---|---:|---|---:|
| Sort TITLE | 381 → 49 | −87% | 2190 → 99 | −95% |
| Sort ARTIST | 532 → 41 | −92% | 3271 → 120 | −96% |
| Group ARTIST | 48 → 35 | −27% | 223 → 151 | −32% |
| Group ALBUM | 158 → 67 | −58% | 554 → 207 | −63% |
| Group FOLDER | 14 → 8 | −43% | 54 → 46 | −15% |
| Filter "mua" | 40 → 19 | −53% | 207 → 119 | −43% |

Thứ tự sort giữ đúng như bản tham chiếu (bản regex TASK 16), được test assert.

## Chỉ đo After (không có Before tương đương)

| Chỉ số | After | Điều kiện |
|---|---|---|
| Frame khi cuộn Home | 348 frame, jank 2,3%, p50 18 / p90 20 / p95 21 / p99 21 ms | 8 lần swipe, `dumpsys gfxinfo`, 3 lần |
| Frame khi cuộn Thư viện | 148 frame, jank 4,8%, p50 18 / p90 20 / p95 21 ms | Như trên |
| CPU nền, SoundCloud HLS, màn hình tắt | 17,4% một lõi | 3 × 30 s, `/proc/pid/stat`; thread `ExoPlayer:Playback` ≈10% và `MediaCodec_loop` ≈3%; main/RenderThread ≈0% |
| CPU nền, local, màn hình tắt | 7,6% một lõi | 3 × 30 s |

Frame và CPU nền không có số Before vì TASK 18B không đổi code ở hai đường này. Mã giải mã trên emulator x86 là software codec, nên các số CPU không đại diện cho máy thật.
