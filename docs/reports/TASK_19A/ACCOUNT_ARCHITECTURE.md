# TASK 19A – Kiến trúc tài khoản

## 1. Mục tiêu
- Đăng nhập bằng Firebase Authentication (Email/Password) hoặc dùng chế độ Khách hoàn toàn cục bộ.
- Dữ liệu cá nhân tách riêng theo Firebase UID hoặc Khách.
- Dữ liệu dùng chung (file nhạc, bản tải, cache…) không bị nhân bản hay tải lại khi đổi tài khoản.
- Vẫn dùng 1 ExoPlayer và 1 MediaSession.

## 2. Phương án: một Room database cho mỗi không gian dữ liệu

| Không gian | Database | Ghi chú |
|---|---|---|
| Khách | `nghenhac.db` (file cũ) | Toàn bộ dữ liệu trước 19A ở lại đây. Không migrate, không đổi schema. |
| Tài khoản Firebase | `nghenhac_u_<hex>.db` | `<hex>` là 10 byte đầu của SHA-256(UID). Tên file không chứa UID gốc. |

Mọi database dùng cùng schema Room **v3** và cùng chuỗi migration hiện có.

**Vì sao không thêm cột `ownerId`:**
- Không đổi schema, nên không cần migration v3→v4 và không có rủi ro mất dữ liệu cũ.
- Cách ly mang tính cấu trúc: mọi DAO, LiveData, Recommendation, Daily Mix, Smart Playlist, Wrapped và Stats tự động chỉ thấy dữ liệu của không gian đang mở, không phải sửa từng câu SQL.
- Không phải sửa thuật toán Recommendation (đúng ràng buộc của task).

### Dữ liệu dùng chung nằm ở DB Khách (`app.sharedDatabase`)
- `download_tasks`: engine tải và bản ghi tải. Đổi tài khoản không bao giờ tải lại.
- `local_tracks` có `imported=1` (nhạc nhập qua SAF).
  - `MusicRepository` của tài khoản đọc danh sách import từ DB dùng chung.
  - Lệnh import luôn ghi vào DB dùng chung.
- Metadata `local_tracks` khác (bài được yêu thích, nằm trong playlist hoặc lịch sử) được ghi vào DB của không gian đang mở. Cách này giữ khóa ngoại và TrackKey/origin identity; không bao giờ ghép bài theo tiêu đề.

### Prefs và thư mục
- Prefs riêng theo không gian: Khách giữ tên cũ, tài khoản dùng hậu tố `__<scopeId>`:
  - `search_history`: lịch sử tìm kiếm;
  - `native_playback`: Queue / PlaybackSnapshot;
  - `personalization`: cấu hình gợi ý cá nhân;
  - `guest_import`: bảng ánh xạ playlist đã nhập.
- Lyrics, offset lyrics và cấu hình lyric theo bài: Khách dùng `files/lyrics`, tài khoản dùng `files/accounts/<scopeId>/lyrics`.
- Prefs dùng chung:
  - `appearance` (theme), `local_equalizer`, `favorite_filters`, `library_filters`;
  - `privacy`, `download_notifications`;
  - `account_session` (lựa chọn không gian).
- Cache dùng chung: artwork, kết quả tìm kiếm online. MediaStore và SAF không phụ thuộc tài khoản.

## 3. Thành phần

| Lớp | Vai trò |
|---|---|
| `account/AccountScope` | Định danh không gian: `guest` hoặc `u_<hex>`. Sinh tên DB, prefs và thư mục. |
| `account/AccountSession` | Không gian đang mở, cờ `ready`, bộ đếm `generation`, listener; lưu lựa chọn vào `account_session` (chỉ `mode` + `uid`). |
| `account/FirebaseAccounts` | Lớp duy nhất gọi Firebase Auth: sign in, register + display name, reset password, rename, sign out. Chuyển lỗi sang tiếng Việt. |
| `account/AccountGate` | `ActivityLifecycleCallbacks`: mọi Activity (trừ Login/Register) bị chuyển về Login khi chưa chọn không gian. |
| `account/GuestImport` | Sao chép dữ liệu Khách vào tài khoản theo yêu cầu, idempotent. |
| `MusicApplication.openScope()` | Mở DB của không gian (cache, không đóng) rồi tạo lại `repository`, `personal`, `searchHistory`. |
| `ui/account/*` | `LoginActivity`, `RegisterActivity`, `AccountActivity`, `AccountFlow`. |

**Không lưu mật khẩu hoặc token thủ công.** Firebase SDK tự lưu phiên. Ứng dụng chỉ lưu `mode` và `uid`.
- Khi khởi động, phiên Firebase đã lưu chỉ được khôi phục nếu SDK vẫn báo đúng UID đó đang đăng nhập (chạy được cả khi offline).
- Không có user Firebase thì không bao giờ "giả đăng nhập".

## 4. Luồng điều hướng
- **Chưa có lựa chọn:** `AccountGate` chuyển về `LoginActivity`.
  - Nếu intent ban đầu là intent tường minh của chính app và không phải MAIN, nó được giữ trong `EXTRA_NEXT` để mở lại sau khi chọn không gian.
- **Phiên Firebase hợp lệ:** mở Home của tài khoản.
- **Phiên Khách:** mở Home với dữ liệu Khách.
- **Đăng xuất / Chuyển tài khoản / Rời Khách:** gọi `account.leave()`, rồi Login mở thành task mới (`NEW_TASK|CLEAR_TASK`), sau đó Firebase `signOut()`.
- **Các điểm vào khác:** notification (`AudioPlayerActivity`), share/deep link (`SoundCloudShareActivity`), Settings và các Activity phụ đều đi qua `AccountGate`.
  - `MainActivity` và `SoundCloudShareActivity` dừng `onCreate` sớm nếu bị chặn.
  - Sau mỗi lần đổi không gian, UI được tạo lại hoàn toàn, nên ViewModel và observer của không gian cũ bị huỷ.

## 5. Đổi tài khoản khi đang phát
`AccountSession.activate()` chạy trên main thread theo đúng thứ tự:

1. **`beforeSwitch`** (`AudioPlaybackService`):
   - `pause`;
   - huỷ `saveProgress`/`saveSoon`;
   - `ListeningTracker.close()` (kết thúc event của tài khoản cũ);
   - `captureSnapshot()` (lưu queue cũ);
   - `stop` + `clearMediaItems`.
2. `generation++`, `openScope(next)`, lưu lựa chọn bằng `commit()`.
3. **`afterSwitch`**:
   - tracker mới gắn với repository mới;
   - snapshot store mới của không gian mới;
   - `closeInterruptedListening`;
   - restore queue ở trạng thái **tạm dừng** (không tự phát).

**An toàn với callback đến muộn:**
- Tracker giữ repository lúc nó được tạo, nên checkpoint đến muộn vẫn ghi vào DB của tài khoản cũ.
- Lệnh ghi snapshot giữ store tại thời điểm enqueue.
- UI và restore kiểm tra `generation` trước khi áp dụng.

**Sau đăng xuất (`ready=false`):**
- Không có snapshot store nào (`null`), queue hiển thị rỗng.
- Việc dọn player không thể ghi đè queue của Khách. Lỗi này được phát hiện khi E2E và đã sửa (xem CHANGELOG).

## 6. Nhập dữ liệu Khách (`GuestImport`)
- **Chỉ đọc DB Khách, ghi trong một transaction của DB tài khoản.**
  - Trước tiên chèn các dòng `local_tracks` được tham chiếu (giữ TrackKey).
  - Favorites, Saved Links, Listening Events: `INSERT … CONFLICT_IGNORE` theo khóa chính (event theo UUID).
  - History: chèn mới, hoặc giữ `playedAt` lớn nhất.
- **Playlist:**
  - Ánh xạ `p<guestId>:<createdAt>` → id playlist của tài khoản, lưu trong prefs `guest_import__<scopeId>`.
  - Lần đầu: tạo bản sao giữ nguyên thứ tự (kể cả bài lặp) với `entryId` mới, kèm ảnh bìa. Trùng tên thì thêm hậu tố " (Khách)". Không ghi đè playlist sẵn có.
  - Lần sau: chỉ nối các bài còn thiếu.
- Luôn có hộp thoại xác nhận trước khi nhập. Dữ liệu Khách không bị xoá hay sửa. Nhập lại không tạo bản trùng.

## 7. Firebase
- Project `nghenhac-d27a7`, gói Spark, chỉ bật provider Email/Password.
- **Dependency:** Firebase BoM 35.2.0 + `firebase-auth`, plugin `com.google.gms.google-services` 4.6.0.
- **Không dùng:** Google Sign-In, Credential Manager, SHA, Firestore, Storage, Functions, Anonymous Auth.
- `app/google-services.json` đã được thêm vào `.gitignore`. Trước đây file này chưa được ignore.
