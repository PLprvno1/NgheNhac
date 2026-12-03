# Kết quả kiểm thử – TASK 15

Môi trường:
- Windows 11, Temurin JDK 17.0.20, Android SDK (API 37), Python 3.12 (Chaquopy 3.12, theo thay đổi sẵn có của người dùng trong `pythonresolver/build.gradle.kts`), yt-dlp 2026.11.23.
- AVD **Pixel_4** có sẵn, `emulator-5554`, Android 17, x86_64. Không tạo AVD mới, không wipe, không uninstall.
- Phân loại: **live** = mạng thật; **controlled** = lỗi được tạo có chủ đích; tất cả trên **emulator**, không có thiết bị thật.

## Build / unit / lint

| Hạng mục | Demo | Standard |
|---|---|---|
| `assembleDebug` | PASS | PASS |
| Unit test | **PASS 73/73** (68 cũ + 5 `SoundCloudStreamPolicyTest`) | **PASS 73/73** |
| Lint | **0 lỗi, 11 cảnh báo** (giống baseline TASK 14, không có cảnh báo mới trong file của TASK 15) | **0 lỗi, 11 cảnh báo** |
| Instrumentation hồi quy đầy đủ (10 test cũ) | **NOT_TESTED** ở TASK 15 (người dùng dừng trước bước này) | **NOT_TESTED** |
| `BuildConfig.SOUNDCLOUD_NATIVE_STREAM_ENABLED` | true | false (Widget như cũ) |

## SoundCloud native (live, emulator)

| Ca | Kết quả |
|---|---|
| Full track native qua Media3 AAC HLS 160k (Hiraeth 05:46) | **PASS** |
| Màn hình tắt / Home, position tăng (`logs/screen-off-hiraeth.jsonl`) | **PASS** |
| Duration, seek đến 5:00, Next (`Task15SoundCloudStreamTest`) | **PASS** |
| Preview (SNIP) bị bỏ qua trong queue | **PASS** |
| 403 CDN (controlled) → resolve lại, phát tiếp | **PASS** |
| Đổi queue liên tiếp, không bị kết quả cũ ghi đè | **PASS** |
| Preflight bị hủy không gọi callback | **PASS** |
| Snapshot chỉ chứa permalink, không có URL ký | **PASS** |
| Live SoundCloud Search (Tavily) → queue 8 bài native (`screenshots/02`, `03`) | **PASS** (blocker TASK 14 đã gỡ) |
| Phát nền liên tục ≥ 15 phút, tự chuyển bài (`logs/long-run-16min.jsonl`) | **PARTIAL**: 12 phút 43 giây liên tục với màn hình Asleep, tự chuyển bài hai lần (Sentinel → Incredulity → Phoenix), không có lỗi stream; dừng lúc 18:32:09 do có người dùng thao tác trên emulator. Queue khác của người dùng (The Best Of Lệ Quyên…) cũng phát native `hls_aac_160k`. |
| Wake lock (`logs/long-run-resources.txt`) | **PASS**: `ExoPlayer:WakeLockManager` giữ khi phát, nhả khi pause |
| CPU / RAM (một mẫu, emulator) | 12% CPU, PSS ~340 MB (gồm CPython) |
| Notification MediaStyle foreground (`dumpsys`) | **PASS**: service `isForeground=true`, `types=mediaPlayback`, MediaStyle |
| Sleep Timer cuối bài và ownership với Widget/IFrame (test đã viết) | **NOT_TESTED** (người dùng dừng trước khi chạy) |
| Media button, mất mạng và phục hồi, force-stop rồi khôi phục phiên | **NOT_TESTED** |
| Hết hạn URL tự nhiên (~2 giờ) | **NOT_TESTED** (chỉ có controlled 403) |
| Bluetooth, tai nghe, audio becoming noisy | **NOT_TESTED**, chỉ có emulator |

## Lỗi thật phát hiện và đã sửa
1. Resolver: The Following bị `OTHER_API_REJECTED` vì upstream tự gọi download gốc. Đã sửa bằng cách cho stream đặt `downloadable=False`.
2. App: chia sẻ link → resolve OK nhưng không phát, vì Activity không giữ MediaController. Đã sửa bằng `playNativeItems` mượn controller tạm thời.
3. Harness: lần chạy dài đầu tiên không hợp lệ, vì `am instrument` kill process khi test kết thúc. Đã chạy lại bằng UI thật.

## Dữ liệu test còn lại (người dùng chọn giữ)
Room cuối phiên: `logs/room-after-final.json`, `integrity_check=ok`, schema v3. Bộ instrumentation legacy để lại các dòng sau, đều trong khung giờ chạy test sau 19:00:
- 12 track "Queue fixture" (A/B/C) cùng lịch sử nghe; file MediaStore của chúng đã bị test xóa.
- Một bản tải `DIRECT:` "Chopin.Nocturne…ogg" (Task13LiveTest) cùng file MP3.
- 38 listening event sau 19:00, gồm các lượt test phát hai bài local của người dùng.

Không có dữ liệu nào của người dùng bị mất. Người dùng đã quyết định **giữ nguyên** các dòng này, nên không dọn.

## Bảo toàn dữ liệu
- Room baseline (`logs/room-before.json`): schema v3, `integrity_check=ok`. TASK 15 không đổi schema, không ghi Room.
- Room sau kiểm thử: **NOT_TESTED**, vì người dùng dừng trước bước đối chiếu.
- APK luôn được cài bằng `install -r`, không xóa dữ liệu.
- Snapshot queue cũ đã sao lưu ngoài repo. Không khôi phục, vì người dùng đã tạo queue mới trong lúc kiểm thử.
