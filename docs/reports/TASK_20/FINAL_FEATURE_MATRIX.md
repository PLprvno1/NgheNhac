# TASK 20 – Ma trận tính năng cuối

## Chú thích

- **Cột trạng thái:**
  - PASS: có bằng chứng (test hoặc E2E) trong TASK 20 hoặc ở task gần nhất mà source liên quan không đổi.
  - PARTIAL: chạy được nhưng có giới hạn đã ghi rõ.
  - BLOCKED / NOT_TESTED: chưa có bằng chứng.
- **Các cột D/S:** D = Demo, S = Standard.
- **Ký hiệu trong ô:** ✔ có; ✖ không; — không áp dụng.

## 1. Nguồn nhạc

| Tính năng | Local | YouTube | SoundCloud | D | S | Trạng thái | Bằng chứng |
|---|---|---|---|---|---|---|---|
| Tìm kiếm | ✔ chỉ mục không dấu | ✔ Data API v3 | ✔ Tavily + oEmbed | ✔ | ✔ | PASS | E2E TASK 20 (SoundCloud), `Task14*` |
| Phát | ✔ ExoPlayer | ✔ IFrame (foreground) | D: ✔ native HLS · S: Widget/ngoài app | ✔ | ✔ | PASS (YouTube: smoke TASK 10) | E2E TASK 20, `Task15SoundCloudStreamTest` (TASK 15) |
| Phát nền, tắt màn hình | ✔ | ✖ (điều khoản) | D ✔ · S ✖ | ✔ | Local | PASS | Phát nền 4 phút liên tục (TASK 20) |
| Notification / lockscreen | ✔ | ✖ | D ✔ | ✔ | Local | PASS | E2E TASK 20 (notification media) |
| Next / Previous / phím media | ✔ | theo IFrame | D ✔ | ✔ | ✔ | PASS | E2E TASK 20 (Next khi tắt màn hình) |
| Queue, shuffle, repeat, kéo thả | ✔ | ✖ | D ✔ | ✔ | Local | PASS | `Task15B1IdentityTest`, `Task16LibraryTest` |
| Snapshot, khôi phục ở trạng thái tạm dừng | ✔ | ✖ | D ✔ (permalink) | ✔ | Local | PASS | `Task10SnapshotTest`, `Task19AAccountTest` |
| Hàng đợi trộn nguồn (MixedQueue) | ✔ | bị loại | D ✔ · S bị loại | ✔ | ✔ | PASS | `Task15FinalTest`, Smart Mix "Phát tất cả" (TASK 20) |
| Tải về | — | D ✔ (yt-dlp) | D ✔ (chỉ bản gốc được phép tải) | ✔ | ✖ | PARTIAL | TASK 15A; phụ thuộc mạng và nguồn |
| Chuyển đổi MP3 (MediaCodec + LAME) | — | D ✔ | D ✔ (khi cần) | ✔ | ✖ | PASS | `Task07BConversionTest` (TASK 20) |
| Local-first, phát offline | ✔ | — | D ✔ (bản tải) | ✔ | ✔ | PASS | `Task12OfflineOwnershipTest`; E2E offline TASK 20 |
| Báo lỗi offline / bài bị giới hạn | ✔ | ✔ | ✔ (tiếng Việt) | ✔ | ✔ | PASS | Ảnh `t20-04-offline-sc.png` |

## 2. Thư viện và cá nhân

| Tính năng | D | S | Trạng thái | Bằng chứng |
|---|---|---|---|---|
| Thư viện thiết bị, nhóm Nghệ sĩ/Album/Thư mục, sắp xếp, chọn nhiều | ✔ | ✔ | PASS | `Task16LibraryTest` 4/4 |
| Nhập file/thư mục qua SAF | ✔ | ✔ | PASS | `Task14LocalIndexTest`, TASK 16 |
| Yêu thích (Local + SoundCloud) | ✔ | ✔ | PASS | `Task15B2FavoritesTest` (D + S) |
| Playlist: tạo, thêm, phát, kéo thả, ảnh bìa | ✔ | ✔ | PASS | `Task15B3PlaylistTest`; E2E TASK 20 |
| Lịch sử nghe | ✔ | ✔ | PASS | E2E TASK 20 (offline) |
| Gợi ý, Smart Playlist, Daily Mix | ✔ | ✔ | PASS | `Task08PersonalizationTest`; Smart Mix live |
| Thống kê, Wrapped | ✔ | ✔ | PASS | `Task07StatsTest`; Wrapped Espresso PASS trong `Task12AActionsTest` |
| Equalizer | ✔ | ✔ | PASS | `Task07AudioToolsTest#usePlatformEffectAndMeasurePlaybackSamples` (`Task10FeaturesTest` FAIL vì thiếu fixture, không phải lỗi sản phẩm) |
| Sleep Timer (theo giờ / hết bài hiện tại) | ✔ | ✔ | PASS | `Task07AudioToolsTest#wallTimeAndNaturalMediaBoundaryUseTheExistingService` |
| Visualizer | ✔ | ✔ | PASS | `Task07AudioToolsTest` (đo mẫu PCM); mở/đóng từ Settings (TASK 20) |
| Lyrics (LRC nhập tay hoặc chọn file, đồng bộ, offset) | ✔ | ✔ | PASS (TASK 10/18A) | Không có thay đổi source sau đó |
| Download Manager | ✔ | ✖ | PASS | `Task13IntegrityTest` 2/2 |

## 3. Tài khoản, giao diện, hệ thống

| Tính năng | D | S | Trạng thái | Bằng chứng |
|---|---|---|---|---|
| Chế độ Khách | ✔ | ✔ | PASS | E2E TASK 20 |
| Tách dữ liệu theo UID (DB/prefs/thư mục) | ✔ | ✔ | PASS | `Task19AAccountTest` 8/8 (D), 3/3 (S), dùng UID giả |
| Đổi tài khoản khi đang phát, callback đến muộn | ✔ | ✔ | PASS | `Task19AAccountTest#switchingWhilePlaying…` |
| Nhập dữ liệu Khách | ✔ | ✔ | PASS (logic) | `Task19AAccountTest#guestImport…` |
| Firebase đăng ký / đăng nhập / quên mật khẩu với dịch vụ thật | ✔ | ✔ | **BLOCKED** | Agent không nhập mật khẩu production |
| Theme Sáng/Tối, điều hướng | ✔ | ✔ | PASS | `Task18AUiTest` 4/4 |
| Settings → các màn phụ | ✔ | ✔ | PASS (thủ công) | Espresso `settingsActions…` flaky; kiểm thủ công PASS |
| Điện thoại thật, Bluetooth, phát nhiều giờ | – | – | NOT_TESTED | Chỉ có AVD Pixel_4 |

## 4. Chưa hỗ trợ (ngoài phạm vi)

- Cloud Sync, backup.
- Google Sign-In, MFA, xoá tài khoản.
- Phát nền YouTube.
- Tự tải lời bài hát.
- Phát SoundCloud private, playlist (set) native.
- Bản release ký số, phát hành trên Store.
