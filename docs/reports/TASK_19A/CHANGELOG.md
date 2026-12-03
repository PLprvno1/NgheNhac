# TASK 19A – CHANGELOG

## Gradle / cấu hình
- `gradle/libs.versions.toml`:
  - thêm `firebaseBom = 35.2.0`, `googleServices = 4.6.0`;
  - thêm thư viện `firebase-bom`, `firebase-auth` và plugin `google-services`.
- `build.gradle.kts`: plugin `google-services` (`apply false`).
- `app/build.gradle.kts`: áp dụng plugin `google-services`; thêm `platform(firebase-bom)` + `firebase-auth`.
- `.gitignore`: thêm `/app/google-services.json`. Trước task, file này chưa được ignore.
- Room schema giữ nguyên **v3**: không migration, không destructive migration.

## Mã mới
- `account/AccountScope.java`: định danh không gian; sinh tên DB, prefs và thư mục.
- `account/AccountSession.java`: không gian hiện tại, `ready`, `generation`, listener, trình tự chuyển đổi.
- `account/FirebaseAccounts.java`:
  - Sign in, Register (+ display name), Reset password, Rename, Sign out;
  - chuyển lỗi Firebase sang thông báo tiếng Việt;
  - cấu hình Firebase thiếu hoặc lỗi không bao giờ chặn chế độ Khách.
- `account/AccountGate.java`: chặn mọi Activity khi chưa chọn không gian, chuyển về Login (giữ `EXTRA_NEXT` an toàn).
- `account/GuestImport.java`: nhập dữ liệu Khách idempotent.
- `ui/account/LoginActivity.java`, `RegisterActivity.java`, `AccountActivity.java`, `AccountFlow.java`.
- Layout `activity_login.xml`, `activity_register.xml`, `activity_account.xml`.
- Drawable `account_avatar` và 7 icon `ic_account_*`.
- `values/strings_account.xml`: toàn bộ chuỗi tiếng Việt.
- Style `Widget.NgheNhac.Field`: ô nhập Outlined; `errorIconDrawable=@null` để nút hiện/ẩn mật khẩu vẫn dùng được khi đang báo lỗi.

## Mã sửa
- **`MusicApplication`**:
  - `sharedDatabase` (DB Khách và dữ liệu dùng chung);
  - `account`, `openScope()`, cache DB theo tài khoản;
  - `repository`, `personal`, `searchHistory`, `database` là `volatile` và được tạo lại khi đổi không gian;
  - cài `AccountGate`.
- **`MusicRepository`**: tách DAO dùng chung (`shared`) cho nhạc import SAF và danh sách bản tải.
- **`SearchHistory`**: constructor nhận tên prefs.
- **`AudioPlaybackService`**:
  - listener đổi tài khoản (pause → kết thúc ListeningTracker → lưu snapshot → clear → gắn tracker/snapshot mới → restore tạm dừng);
  - tracker gắn với repository;
  - snapshot store theo không gian;
  - **sau đăng xuất không có snapshot store**.
- **`PersonalizationModel`, `ListeningStatsViewModel`**: giữ tham chiếu DB khi đăng ký/huỷ observer; prefs cá nhân hoá theo không gian; bản tải lấy từ `sharedDatabase`.
- **`OfflineMusicActivity`**: bản tải từ `sharedDatabase`.
- **`LyricsRepository`**: thư mục lyrics theo không gian.
- **`PlaylistArtwork`**: khóa cache ảnh playlist có thêm scope id (id playlist trùng nhau giữa các DB).
- **`LibraryDao`**: thêm `favoriteCount()`, `playlistCount()`, `listenedTotal()`.
- **`MainActivity`**: kiểm tra `AccountGate`; thêm extra `OPEN_FAVORITES`; mục menu "Tài khoản của tôi".
- **`SoundCloudShareActivity`**: kiểm tra `AccountGate`.
- **`LibraryFragment`**: `PLAYLIST` chuyển thành public (dùng cho lối tắt Playlist).
- **`SettingsActivity`**, `activity_settings.xml`, `menu/main_options.xml`: mục mở trang Tài khoản.
- **`AndroidManifest.xml`**: khai báo `LoginActivity`, `RegisterActivity` (`exported=false`, `adjustResize`) và `AccountActivity`.

## Lỗi phát hiện và sửa trong lúc kiểm thử
1. **Đăng xuất ghi đè queue của Khách (nghiêm trọng, đã sửa)**
   - Nguyên nhân: trạng thái đã đăng xuất dùng scope id `guest`. Snapshot store trỏ vào `native_playback` của Khách, nên khi player bị dọn, một queue rỗng được ghi đè lên.
   - Sửa: `ready=false` thì không có store. `captureSnapshot` bỏ qua khi store là `null`.
   - Có test hồi quy `signOutNeverOverwritesTheGuestQueue`. Đã kiểm tra lại trên UI: Rời Khách → Login → Khách, queue Khách được khôi phục `PAUSED(2)`.
2. **Hộp thoại "Đăng nhập hoặc tạo tài khoản" bị xếp chồng nút:** nút xác nhận đổi thành "Tiếp tục".
3. **Ô "Thời gian nghe" xuống dòng ("0 giờ 8 phút") làm che nhãn:** đổi sang định dạng gọn ("8 phút", "2,5 giờ").
4. **Icon lỗi đè nút hiện/ẩn mật khẩu:** đặt `errorIconDrawable=@null`.
5. **Lint phát sinh 6 cảnh báo mới; đã sửa hết:**
   - `ApplySharedPref`: `commit()` là có chủ đích, đã ghi lý do và suppress;
   - `DefaultLocale`;
   - `PluralsCandidate` (tiếng Việt không có số nhiều);
   - 2 chuỗi không dùng.

## Test mới
- `androidTest/.../account/Task19AAccountTest.java`: 8 test (xem TEST_RESULTS).
- Hai helper dọn fixture tạm thời đã bị xoá khỏi source sau khi chạy.
