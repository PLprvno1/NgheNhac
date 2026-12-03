# TASK 18B – Test Results

| Hạng mục | Profile | Kết quả | Chi tiết |
|---|---|---|---|
| Build `assembleDebug` + `assembleDebugAndroidTest` | Demo | PASS | — |
| Unit test | Demo | PASS | 92/92 |
| Lint | Demo | PASS | 0 error, 11 warning (bằng baseline) |
| Build | Standard | PASS | `-PdemoDownloads=false` |
| Unit test | Standard | PASS | 92/92 |
| Lint | Standard | PASS | 0 error, 6 warning (bằng baseline) |
| `Task18BPerformanceTest` (4) | Demo | PASS | Log PERF18B: `logs/perf18b-logcat.txt` |
| `Task18BStreamTest` (2) | Demo | PASS | — |
| `Task19AAccountTest` (8) | Demo | PASS | Case Guest chứng minh không gọi Firebase |
| `Task12OfflineOwnershipTest`, `Task10SnapshotTest` (hồi quy) | Demo | PASS | 2/2 |
| `Task18BStreamTest` (2) + `normalizeIsIdenticalToTheRegexVersion` + `repeatedScopeSwitchesStayBoundedAndIsolated` | Standard | PASS | 4/4; prewarm không làm gì ở Standard |
| E2E live: mở app → Guest → Search SoundCloud → phát → Next → Home + tắt màn hình 60 s → Thư viện → phát local | Demo | PASS | `logs/e2e.txt`, screenshot 01–04. Script lần 1 dừng ở bước Thư viện vì màn Now Playing còn mở; chạy tiếp thủ công các bước còn lại đều PASS |
| Smoke Standard: khởi động Guest → Thư viện → phát local, không crash | Standard | PASS | `logs/smoke-standard.txt`, screenshot 05 |
| Firebase live E2E | — | BLOCKED | Agent không nhập mật khẩu vào identity provider production (giống TASK 19A) |
| Test suite legacy đầy đủ | — | NOT_TESTED | Theo yêu cầu không chạy |

Tổng instrumentation: Demo 16/16, Standard 4/4.

## Cleanup

- Test APK `com.example.nghenhac.test` đã gỡ.
- `nghenhac.db` khôi phục về baseline 18B. Row-diff mọi bảng: missing 0 / extra 0; `integrity_check = ok`; `user_version = 3`.
- `shared_prefs` khôi phục trùng byte với baseline (20 file). Đã xoá `account_session.xml`, `library_filters.xml` và một file `task10-snapshot-*` do test tạo.
- DB, prefs và thư mục của các UID giả do test tự dọn; không còn `nghenhac_u_*`.
- Demo cuối đã cài lại: SHA-256 `60AD13E165F045E90FEC9D1B656337F09AE765A52797A9B6CBACE70E19D77C09`. Khởi động vào màn Login như trước task, không crash.
