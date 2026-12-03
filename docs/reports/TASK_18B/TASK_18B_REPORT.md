# TASK 18B – Performance Optimization: Báo cáo

**Trạng thái chung: PARTIAL.** Mọi hạng mục tối ưu và test trong phạm vi đều PASS. Firebase live vẫn BLOCKED từ TASK 19A, và một số chỉ số chỉ đo được trên emulator hoặc bản debug.

## Kết quả chính (median 3 lần, Pixel_4 AVD, APK debug)

| Hạng mục | Before → After | Kết quả |
|---|---|---|
| Cold start → Login | 1666 → 1456 ms (−12,6%) | PASS |
| Cold start Guest | 2067 → 1980 ms (−4,2%) | PASS (cải thiện nhỏ) |
| `Application.onCreate` | ≈370 → ≈128 ms | PASS: Guest/Login không còn khởi tạo Firebase |
| SoundCloud chọn bài → phát | 10,6 → 8,1 s (−24%); 6,0 s (−44%) nếu warm-up đã xong | PASS |
| Resolve trùng lặp | gộp về 1 call | PASS |
| Sort thư viện 5.000 bài | 2,2–3,3 s → 0,1 s (−95%) | PASS |
| Group / filter 5.000 bài | −15% đến −63% | PASS |
| Chuyển tài khoản | 4 ms, cache DB có giới hạn | PASS (giữ nguyên) |
| RAM idle / khi phát | không đổi (±0,2%) | PASS (không có rò rỉ) |
| Next/Previous | không cải thiện (do mạng) | PARTIAL |
| Frame khi cuộn, CPU nền | chỉ có After: jank 2–5%, CPU 7,6% (local) / 17,4% (HLS) | NOT_TESTED Before |
| Firebase live | — | BLOCKED |

Chi tiết: `PERFORMANCE_BENCHMARK.md`, `CHANGELOG.md`, `TEST_RESULTS.md`.

## Đã thay đổi

1. Firebase lazy: chỉ khởi tạo khi phiên đã lưu ở mode `firebase`.
2. SoundCloud: gộp các resolve đồng thời; prewarm `client_id` sau khi search (chỉ Demo); dùng lại một TLS context.
3. Thư viện: `normalize` không dùng regex, có đường tắt ASCII; memo cho mỗi lần sort hoặc group; compile regex khoảng trắng một lần.

## Ràng buộc được giữ

- Kiến trúc: Java/XML, Room v3, DB theo UID, Firebase Auth, Media3; đúng một ExoPlayer và một MediaSession.
- Phát nhạc: không tăng buffer hay cache; không đổi cơ chế truy cập stream.
- Thiết bị: không tạo AVD, không wipe, không uninstall app, không clear data. Dữ liệu được khôi phục đúng baseline (row-diff 0/0, prefs trùng byte).
- Không log secret; không đụng `google-services.json`; không commit hoặc push.

## Kiểm thử

- Demo: build, 92 unit test, lint PASS; instrumentation 16/16.
- Standard: build, 92 unit test, lint PASS; instrumentation 4/4; smoke PASS.
- E2E live trên Demo: PASS.
- Demo cuối đã cài lại: SHA-256 `60AD13E1…D77C09`.

Dừng tại TASK 18B, không chuyển sang TASK 20.
