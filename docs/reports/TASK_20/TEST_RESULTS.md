# TASK 20 – Kết quả kiểm thử

**Môi trường:** AVD `Pixel_4` (`emulator-5554`, Android 17, x86_64), JDK 17. Không có điện thoại thật nên phần đó là NOT_TESTED.

## 1. Build, unit test, lint (một lượt cuối cho mỗi profile)

| Profile | Build `assembleDebug` + `assembleDebugAndroidTest` | Unit | Lint | Log |
|---|---|---|---|---|
| Demo | PASS | 92/92 | 0 lỗi / 11 cảnh báo (bằng baseline) | `logs/gradle-demo-tail.txt`, `logs/lint-demo.sarif` |
| Standard (`-PdemoDownloads=false`) | PASS | 92/92 | 0 lỗi / 6 cảnh báo (bằng baseline) | `logs/gradle-standard-tail.txt`, `logs/lint-standard.sarif` |

## 2. Instrumentation – Demo (52 case trên 18 lớp)

| Lớp | Case | Kết quả | Phân loại |
|---|---|---|---|
| `Task15B3PlaylistTest` | 4 | PASS | |
| `Task16LibraryTest` | 4 | PASS | |
| `Task07BConversionTest` | 3 | PASS | |
| `Task15B2FavoritesTest` | 1 | PASS | |
| `Task08PersonalizationTest` | 2 | PASS | |
| `Task18AUiTest` (theme, điều hướng) | 4 | PASS | |
| `Task15FinalTest` (MixedQueue) | 3 | PASS | |
| `Task15B1IdentityTest` | 6 | PASS | |
| `Task07AudioToolsTest` (Sleep Timer, EQ, PCM) | 2 | PASS | |
| `Task07StatsTest` | 1 | PASS | |
| `Task13IntegrityTest` | 2 | PASS | |
| `Task14LocalIndexTest` | 1 | PASS | |
| `Task10SnapshotTest` | 1 | PASS | |
| `Task12OfflineOwnershipTest` | 1 | PASS | |
| `Task19AAccountTest` (AccountSession, dữ liệu riêng, Khách, snapshot khi đổi scope) | 8 | PASS | |
| `Task12AActionsTest` | 5 | 3 PASS / **2 FAIL** | Test cũ lệch hành vi / flaky (xem §5) |
| `Task10FeaturesTest` | 2 | 1 PASS / **1 FAIL** | Lỗi fixture |
| `Task10NativeTest` | 2 | **2 FAIL** | Lỗi fixture |

Tổng: 52 case, **47 PASS, 5 FAIL**. Không case nào fail vì lỗi sản phẩm. Log: `logs/inst-demo-1.txt`, `logs/inst-demo-2.txt`.

## 3. Instrumentation – Standard (6 case)

`Task19AAccountTest` (`scopeNames…`, `favoritesPlaylistsAndSearch…`, `signOutNeverOverwritesTheGuestQueue`), `Task18BStreamTest` (2), `Task15B2FavoritesTest`: **6/6 PASS** (`logs/inst-standard.txt`).

## 4. E2E và smoke trên thiết bị

| Luồng | Kết quả | Bằng chứng |
|---|---|---|
| Khách → Search SoundCloud "Scott Buckley" → phát native | PASS (`PLAYING`) | `logs/e2e-bg.txt`, ảnh 01, 02 |
| Có notification media khi ở Home | PASS | `e2e-bg.txt` |
| **Phát nền 4 phút, tắt màn hình:** vẫn `PLAYING`, vị trí tăng đều 63 → 123 → 183 → 243 s | PASS | `e2e-bg.txt` |
| Chuyển bài bằng phím media khi tắt màn hình (Unraveling → Decoherence) | PASS | `e2e-bg.txt` |
| Library → Bài hát → ⋮ → Thêm vào playlist → Tạo "TASK20 E2E" → Phát tất cả | PASS (`PLAYING` Hiraeth) | ảnh 03 |
| Smart Mix (Daily Mix) → Phát tất cả | PASS (`PLAYING`) | kiểm thủ công |
| **Offline** (tắt Wi‑Fi và dữ liệu): mở app, phát local | PASS | `logs/e2e-offline.txt`, ảnh 05 |
| Offline: chọn bài SoundCloud chưa tải → thông báo tiếng Việt, không crash, không phát nhầm | PASS | ảnh 04 |
| Settings → Visualizer → Back; cuộn tới "Về NgheNhac" | PASS | kiểm thủ công |
| Smoke Standard: khởi động Khách → Thư viện → phát local, 0 crash | PASS | `logs/smoke-standard.txt`, ảnh 06 |
| Mở Demo cuối sau khi khôi phục dữ liệu → Login, 0 crash | PASS | ảnh 07 |
| Firebase live (đăng ký, đăng nhập thật) | **BLOCKED** | Agent không nhập mật khẩu production; người dùng chưa cung cấp bằng chứng live |
| Điện thoại thật, Bluetooth | NOT_TESTED | Không có thiết bị |

## 5. Phân loại các case FAIL

| Case | Nguyên nhân | Loại | Ảnh hưởng sản phẩm |
|---|---|---|---|
| `Task10FeaturesTest#focusManualPauseSleep…`, `Task10NativeTest` (2 case) | Cần dòng download `YTDLP_YOUTUBE:lGvl_94Bb_M` không còn trên máy (`bySource` trả `null`), giống ghi nhận ở TASK 19A | **Lỗi fixture** | Không. Sleep/EQ được phủ bởi `Task07AudioToolsTest` (PASS); queue/ownership được phủ bởi `Task12OfflineOwnershipTest`, `Task15FinalTest` và E2E |
| `Task12AActionsTest#smartMix…` | Test mong "Phát tất cả" mở Player rồi bấm Back. Từ TASK 15 FINAL (MixedQueue) app phát tại chỗ, nên Back đóng Activity | **Test cũ lệch hành vi** | Không. Kiểm thủ công: phát đúng (`PLAYING`) |
| `Task12AActionsTest#settingsActions…` | Espresso `scrollTo` báo "not displayed" cho nút "Về NgheNhac" sát mép dưới, khi máy đang bật animation | **Flaky / môi trường** | Không. Cuộn và mở About thủ công: PASS |

Theo yêu cầu không sửa toàn bộ suite bằng mọi giá, các test cũ được giữ nguyên.

## 6. Bảo mật

| Hạng mục | Kết quả |
|---|---|
| Logcat (~78.000 dòng sau các lượt chạy) không có API key, token, `client_id`, URL ký | PASS (chỉ khớp chuỗi `policy=` của log hệ thống) |
| `SoundCloudStream.Resolved.toString()` ẩn URL; log stream chỉ in mã lỗi | PASS (review source) |
| `google-services.json`, `*.local.properties` nằm trong `.gitignore`, không được track | PASS |
| Không có destructive migration (`addMigrations(1→2, 2→3)`) | PASS |
| Service không export (`exported=false`); chỉ `MainActivity` (launcher) và `SoundCloudShareActivity` (nhận share `text/plain`) được export | PASS |
| Foreground service có `foregroundServiceType` (`mediaPlayback`, `dataSync`) và quyền tương ứng | PASS |
| APK debug chứa API key demo trong `BuildConfig` | Giới hạn đã ghi (không phát tán APK debug) |

## 7. Bảo toàn dữ liệu

- Backup trước khi test: `shared_prefs` (20 file), `databases` (`nghenhac.db`, `-wal`, `-shm`, `task13-process.db`), danh sách file trong `files/`.
- Sau khi dọn: prefs và DB trùng từng byte; danh sách file không đổi; row-diff mọi bảng 0 thiếu / 0 thừa, `integrity ok`, `user_version 3` (`logs/rowdiff-final.json`).
- Fixture do test tạo (playlist "TASK20 E2E", lịch sử/event nghe, `account_session`, `library_filters`, một `task10-snapshot-*`) đã được xoá bằng cách khôi phục baseline. Test APK đã gỡ.
- Wi‑Fi và dữ liệu di động đã bật lại sau luồng offline.
