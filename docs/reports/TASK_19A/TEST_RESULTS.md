# TASK 19A – Kết quả kiểm thử

Thiết bị: AVD `Pixel_4` (`emulator-5554`, Android 17). JDK 17.

## Build / Unit / Lint (mỗi profile chạy 1 lần ở cuối)

| Profile | assemble + androidTest | Unit | Lint | Log |
|---|---|---|---|---|
| Demo | PASS | **92/92** | **0 lỗi / 11 cảnh báo** (bằng baseline) | `logs/build-demo.txt`, `logs/lint-demo.xml` |
| Standard (`-PdemoDownloads=false`) | PASS | **92/92** | **0 lỗi / 6 cảnh báo** | `logs/build-standard.txt`, `logs/lint-standard.xml` |

**Ghi chú về lint:**
- 6 cảnh báo mới do 19A sinh ra đã được sửa trước lượt build cuối (xem CHANGELOG).
- Tất cả cảnh báo còn lại là loại có sẵn từ baseline.
- Standard ít `GradleDependency` hơn vì chạy `--offline`, nên lint không tra được phiên bản mới.
- Lượt lint Demo đầu tiên cần tải một lần artifact `androidx.datastore:datastore-preferences-jvm:1.1.7` (dependency bắc cầu của Firebase) cho lint classpath.

## Instrumentation – TASK 19A (`account/Task19AAccountTest`)

| # | Test | Demo | Standard |
|---|---|---|---|
| 1 | `scopeNamesKeepGuestFilesAndSeparateAccounts`: Khách giữ `nghenhac.db`/prefs/thư mục cũ; mỗi UID có DB, prefs, thư mục riêng; tên file không chứa UID | PASS | PASS |
| 2 | `savedFirebaseChoiceNeedsTheSameSignedInUser`: chỉ khôi phục phiên khi SDK báo đúng UID; không có user thì không giả đăng nhập; phiên Khách được nhớ | PASS | – |
| 3 | `favoritesPlaylistsAndSearchStaySeparatePerSpace`: A có favorite, playlist, lịch sử tìm kiếm; B và Khách không thấy; quay lại A còn đủ; danh sách bản tải dùng chung không đổi | PASS | PASS |
| 4 | `guestImportCopiesOnceAndNeverChangesGuest`: nhập 1 favorite, 1 playlist (+ ảnh bìa, hậu tố "(Khách)" khi trùng tên, không ghi đè playlist có sẵn), 1 link, 1 event; nhập lại không trùng, chỉ cập nhật `playedAt` lớn nhất; DB Khách không đổi | PASS | – |
| 5 | `signOutClosesTheSpaceAndEveryScreenGoesToLogin`: sau `leave()`, mở `MainActivity` thì chuyển sang `LoginActivity` | PASS | – |
| 6 | `firebaseFailuresBecomeVietnameseMessages`: mạng, email đã tồn tại, mật khẩu yếu, email sai, sai thông tin, lỗi khác | PASS | – |
| 7 | `switchingWhilePlayingPausesSavesOldAccountAndRestoresPaused`: đang phát ở A rồi chuyển sang B thì player dừng; event nghe (`listenedMs > 0`) nằm ở DB A, không có ở B; queue B rỗng; quay lại A thì queue A khôi phục, không tự phát | PASS | – |
| 8 | `signOutNeverOverwritesTheGuestQueue`: đăng xuất khi đang phát không ghi đè `native_playback` của Khách; queue tài khoản còn nguyên | PASS | PASS |

- Demo **8/8 PASS** (`logs/instrumentation-demo.txt`).
- Standard **3/3 PASS** (`logs/instrumentation-standard.txt`).
- Các test dùng UID giả qua `AccountSession`, không dùng thông tin đăng nhập Firebase. DB, prefs và thư mục tài khoản do test tạo đều được xoá trong `@After`; đã kiểm tra trên máy là không còn file nào sót lại.

## Hồi quy (Demo)

| Test | Kết quả | Ghi chú |
|---|---|---|
| `Task10SnapshotTest` | PASS | chạy lại trên bản cuối |
| `Task12OfflineOwnershipTest` | PASS | chạy lại trên bản cuối, với phiên Khách đã chọn |
| `Task15B2FavoritesTest` | PASS | |
| `Task08PersonalizationTest` (2) | PASS | |
| `Task07StatsTest` | PASS | |
| `Task10RestorationTest` (2) | **FAIL (môi trường)** | cần các dòng download `YTDLP_YOUTUBE:lGvl_94Bb_M` và `87FGM0_3QZE`; DB baseline trước 19A không có 2 dòng này |
| `Task09ELocalFirstTest` | **FAIL (môi trường)** | cần dòng download `lGvl_94Bb_M` (như trên) |

Log: `logs/instrumentation-demo-regression.txt` và `logs/instrumentation-demo-regression-final.txt`.

Lần chạy `Task12` đầu tiên trên bản cuối fail vì máy đang ở trạng thái "chưa chọn không gian", nên `AccountGate` chuyển Activity sang màn đăng nhập. Đây là hành vi đúng. Khi đặt phiên Khách thì test PASS.

## E2E trên thiết bị (Demo, thao tác thật)

| Bước | Kết quả | Bằng chứng |
|---|---|---|
| Lần đầu mở sau khi cài: chưa có phiên, hiện màn Đăng nhập; FirebaseApp khởi tạo thành công | PASS | ảnh 01 |
| "Sử dụng không cần đăng nhập": vào Home với dữ liệu Khách cũ (Nghe gần đây, Mini Player, lịch sử tìm kiếm cũ) | PASS | – |
| Trang Tài khoản (Khách): "Khách", trạng thái, 0 / 0 / 8 phút, lối tắt, nút "Đăng nhập hoặc tạo tài khoản" | PASS | ảnh 04 |
| Kiểm tra form: ô trống, email sai, mật khẩu < 6 ký tự, tên hiển thị < 2 ký tự (chỉ phía client, không gửi mạng) | PASS | ảnh 02 (bản cuối), ảnh 03 (chụp trước khi bỏ icon lỗi trên ô nhập) |
| Rời Khách: hộp thoại xác nhận, rồi Login; playback dừng (`NONE`); mở lại app vẫn ở Login | PASS | ảnh 05 |
| Quay lại Khách: queue Khách khôi phục ở trạng thái `PAUSED(2)` | PASS (sau khi sửa lỗi) | lần chạy đầu: **FAIL**, queue Khách bị ghi đè rỗng; đã sửa và chạy lại |
| SoundCloud native (Khách): tìm "Scott Buckley" ra 8 kết quả, phát "Beyond These Walls (CC-BY)", `PLAYING(3)` | PASS | ảnh 06, 07, `logs/soundcloud-smoke-demo.txt` |
| Event nghe SoundCloud được kết thúc (`SERVICE_STOP`) và ghi vào DB Khách khi rời Khách | PASS | `room-diff` trước khi dọn |

## Smoke Standard
- Cài Standard đè lên bản cũ, giữ dữ liệu. Mở app vào Home Khách.
- Phát nhạc local (Chopin) đạt `PLAYING(3)`, sau đó `PAUSED(2)`.
- Trang Tài khoản mở được và hiện "Khách".
- **PASS**, xem `logs/standard-smoke.txt`.

## Firebase live

| Hạng mục | Trạng thái | Lý do |
|---|---|---|
| Đăng ký A, B, đăng nhập lại A, đăng xuất trên Firebase thật | **BLOCKED** | Agent không được phép nhập mật khẩu để tạo tài khoản hoặc đăng nhập trên một dịch vụ xác thực production (Firebase Auth của Google), kể cả với tài khoản test. Đây là giới hạn an toàn của agent, không phải lỗi cấu hình. Logic tách dữ liệu A/B/Khách đã được kiểm bằng test 3, 7, 8 (UID giả). Checklist để người dùng tự chạy: `USER_ACTION_REQUIRED.md`. |
| Quên mật khẩu (gửi email thật) | NOT_TESTED | sẽ gửi email ra ngoài |
| Đổi tên hiển thị, trang Tài khoản khi đã đăng nhập, nút Nhập dữ liệu Khách trên UI | NOT_TESTED trên UI | cần phiên Firebase thật; logic nhập đã được kiểm ở test 4 |
| Lỗi Firebase thật (sai mật khẩu, mất mạng) | NOT_TESTED live | ánh xạ lỗi đã được kiểm ở test 6 |

## Bảo toàn dữ liệu
- **Room (DB Khách / dùng chung):** so từng dòng với bản sao DB lúc baseline (`logs/room-before.json`, `logs/room-diff-final.json`): **0 thiếu / 0 thừa** ở mọi bảng, `integrity ok`, `user_version 3`.
- **Fixture đã dọn bằng helper instrumentation tạm (đã xoá khỏi source):**
  - smoke SoundCloud: 1 `listening_events`, 1 `listening_history`, 1 `local_tracks` (bài SoundCloud);
  - smoke Standard: 1 `listening_events`; `playedAt` của media/136 được trả về giá trị cũ.
- **Prefs:** 20 file trùng từng byte với bản sao lưu.
  - Đã khôi phục `native_playback.xml` (bị lỗi ghi đè ở lần E2E đầu), `personalization.xml`, `search_history.xml`, `chaquopy.xml`.
  - Đã xoá các file do test tạo: `account_session.xml`, `search_history__u_*.xml`, 2 file `task10-snapshot-*.xml`.
- **Không còn trên máy:** `nghenhac_u_*.db`, prefs `*__u_*`, thư mục `files/accounts/`.
- **Firebase:** không tạo tài khoản test nào, nên không có gì cần xoá.
- **Còn lại:** `files/datastore/FirebaseHeartBeat….preferences_pb` do Firebase SDK tạo khi khởi động; đây là trạng thái SDK, không phải dữ liệu test.
- Gói test `com.example.nghenhac.test` đã được gỡ sau khi chạy. App `com.example.nghenhac` không bị gỡ cài đặt hay xoá dữ liệu.
- **Bản Demo cuối đã cài:** SHA-256 `dd1a888e8174cf649f88d06f21b1fdbe37ca3c210b495953953cae83139224c1`.
