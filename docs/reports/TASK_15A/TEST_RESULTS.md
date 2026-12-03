# Kết quả kiểm thử – TASK 15A

Môi trường:
- Windows 11, Temurin JDK 17.0.20, Android SDK API 37, Chaquopy Python 3.12, yt-dlp 2026.11.23.
- AVD **Pixel_4** có sẵn (`emulator-5554`, Android 17, x86_64). Không tạo AVD, không wipe, không uninstall, không clear data.
- APK Demo cuối: SHA-256 `06438ba1dd2bebaf…`, trùng với bản cài trên máy.

## Build / unit / lint

| Hạng mục | Demo | Standard |
|---|---|---|
| `assembleDebug`, `assembleDebugAndroidTest` | PASS | PASS |
| Unit test | **PASS 78/78** (76 cũ + 2 mới) | **PASS 78/78** |
| Lint | **0 lỗi, 11 cảnh báo** (bằng baseline; 2 cảnh báo mới phát sinh trong task đã được sửa) | **0 lỗi, 11 cảnh báo** |

## Instrumentation TASK 15A (live, emulator)

| Test | Demo cuối | Standard |
|---|---|---|
| verifiedMappingsOnlyForPairedLicensedTracks | PASS | PASS |
| a1 tải Hiraeth: file đầy đủ, SHA-1, metadata, artwork, Offline Library | PASS | PASS |
| a2 chống trùng | PASS | PASS |
| a3 cancel dọn staging, retry hoàn tất | PASS | PASS |
| a4 mất mạng giữa chừng, retry khi có mạng | PASS | PASS |
| a5 sai SHA-1 không bao giờ COMPLETED (controlled) | PASS | PASS |
| a6 vừa stream vừa tải | PASS | SKIPPED (Standard không có native stream) |
| a7 file bị xóa → `missing`, local-first quay về online (controlled) | PASS | SKIPPED (phụ thuộc a6) |
| zz dọn dẹp | PASS | PASS |

Lượt 1 có **FAIL thật** ở a1 (`cover saved: null`, race artwork/COMPLETED), đã sửa (`logs/instrument-task15a-live-1.txt`).

## Kiểm thử UI thực tế (live, emulator)
Xem `DOWNLOAD_EXPERIMENT_RESULTS.md`: Search, Saved Links, Full Player, hộp xác nhận, bị chặn, đã tải, local-first offline, phát offline khi tắt màn hình. Tất cả **PASS**.

## Hồi quy

| Bộ | Kết quả |
|---|---|
| TASK 15 native streaming (`Task15SoundCloudStreamTest`, live) | **8 PASS, 1 SKIPPED** có chủ ý (long run). Gồm hai ca trước đây NOT_TESTED ở TASK 15, nay PASS: Sleep Timer dừng cuối bài stream và ownership Widget/IFrame tạm dừng stream. |
| Toàn bộ suite Demo (109 test) | 18 lỗi. **17 trùng baseline `32f55a3`** (fixture máy cũ, process-kill do host điều khiển, Python 3.13 so với 3.12). Lỗi thứ 18 `Task12AFlowTest#localSearchFavoritePlaylistReopenAndPlayback` (`RootViewWithoutFocusException` của Espresso) lỗi một lần rồi **PASS khi chạy lại** (`logs/instrument-task12a-flow-recheck-*.txt`) → **lỗi ngẫu nhiên do timing UI**, không phải regression cố định. |
| Toàn bộ suite Standard (109 test) | 15 lỗi, **trùng hoàn toàn** lượt Standard cuối TASK 15 → **0 lỗi mới**. |
| YouTube / local / Download Manager | Trong suite toàn bộ; không có lỗi mới ngoài nhóm có sẵn ở baseline. |

## Hạng mục NOT_TESTED / không áp dụng
- **Thiếu dung lượng:** NOT_TESTED. Không có fixture an toàn để làm đầy bộ nhớ emulator. Code dùng lại kiểm tra `getUsableSpace` và mã lỗi `storage` sẵn có.
- **Lỗi converter với nguồn SoundCloud:** không áp dụng. Mọi nguồn SoundCloud đã xác minh đều là MP3 nên không chuyển đổi. Converter đã được kiểm thử ở TASK 15 (YouTube, SHA-256 trùng từng byte).
- **URL hết hạn:** không áp dụng. URL của tác giả là URL công khai ổn định, không ký. Việc tác giả đổi file được phát hiện bằng SHA-1 (a5).
- **Giao diện Download Manager khi đang tải:** chưa có ảnh chụp, vì Activity không export nên adb không mở trực tiếp được. Tiến trình và trạng thái đã được kiểm chứng qua Room trong instrumentation.
- **Thiết bị thật, Bluetooth, tai nghe:** NOT_TESTED.

## Bảo toàn dữ liệu
- Room trước (`logs/room-before.json`) và sau (`logs/room-after.json`): schema v3, `integrity_check=ok`.
- `download_tasks` 6 → 6 và `saved_links` 1 → 1: mọi bản tải và Saved Link fixture của TASK 15A đã được dọn, `files/download-artwork` rỗng.
- Bản tải của người dùng (Sơn Tùng, OSAD, MCK, Lệ Quyên…) và link YouTube "st" còn nguyên.
- **Dữ liệu test đã dọn (người dùng đồng ý):** sau kiểm thử, `local_tracks` 15 → 23, `listening_history` 15 → 23, `listening_events` 88 → 133 (`logs/room-before-cleanup.json`). Dùng một helper instrumentation tạm (đã gỡ sau khi chạy), xóa đúng: 6 track "Queue fixture" (media 163–165, 174–176) và 2 dòng Sentinel/Hiraeth (media 154, 150) cùng lịch sử nghe; mọi listening event từ 19:40 (45 dòng, toàn bộ do test tạo). Ba bài 100/101/136 có `playedAt` được đặt về lần phát thật cuối (19:24, 19:23, 19:27). Kết quả (`logs/room-after-cleanup.json`): **15 / 15 / 88, đúng bằng trước TASK 15A**, `integrity_check=ok`.
