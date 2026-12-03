# TASK 19A – Firebase Authentication & Account Personalization

## Tóm tắt trạng thái

| Hạng mục | Trạng thái |
|---|---|
| Đăng nhập, đăng ký (tên hiển thị), quên mật khẩu, đăng xuất, nhớ phiên (Firebase Email/Password) | Đã cài đặt. Kiểm tra form và ánh xạ lỗi: PASS. **Live Firebase: BLOCKED** (xem bên dưới) |
| Chế độ Khách cục bộ (không dùng Anonymous Auth, không cần mạng) | PASS |
| Điều hướng: chưa có phiên → Login; Khách → Home; đăng xuất → Login; mọi điểm vào đi qua `AccountGate` | PASS |
| Tách dữ liệu theo UID / Khách (DB, prefs, lyrics riêng; bản tải, SAF, cache dùng chung) | PASS (test 3, 7, 8) |
| Dữ liệu trước 19A ở lại không gian Khách, không tự chuyển sang tài khoản | PASS (DB Khách là file cũ, row-diff 0/0) |
| Nhập dữ liệu Khách (có xác nhận, sao chép hoặc gộp, không trùng, không sửa dữ liệu Khách) | PASS (test 4). UI: NOT_TESTED (cần phiên thật) |
| Đổi tài khoản khi đang phát: pause, kết thúc tracker cũ, lưu snapshot, restore tạm dừng; 1 ExoPlayer, 1 MediaSession | PASS (test 7, 8 và E2E Rời Khách → Khách) |
| Trang "Tài khoản của tôi" | Khách: PASS. Khi đã đăng nhập: NOT_TESTED live |
| Room schema | Không đổi (v3), nên không cần migration test |
| Build / Unit / Lint Demo và Standard | PASS: 92/92 mỗi profile; lint 0 lỗi |
| Instrumentation | Demo 8/8, Standard 3/3 PASS |
| SoundCloud native smoke, Standard smoke | PASS |
| Bảo toàn dữ liệu người dùng | PASS: Room 0 thiếu / 0 thừa; 20 prefs trùng từng byte |
| Cài lại Demo | PASS, SHA-256 `dd1a888e8174cf649f88d06f21b1fdbe37ca3c210b495953953cae83139224c1` |

## BLOCKED: E2E với Firebase thật
- Agent không được phép nhập mật khẩu để tạo tài khoản hoặc đăng nhập trên dịch vụ xác thực production (Firebase Auth của Google), kể cả tài khoản test. Đây là giới hạn an toàn của agent; cấu hình Firebase không có lỗi (`FirebaseApp initialization successful`, app chạy bình thường).
- Đã làm thay:
  - kiểm toàn bộ logic tách dữ liệu, chuyển tài khoản và nhập dữ liệu bằng UID giả trong instrumentation;
  - kiểm form, ánh xạ lỗi và luồng Khách ↔ Login trên thiết bị.
- Không tạo tài khoản Firebase test nào, nên không có gì cần xoá.
- Checklist 11 bước để bạn tự chạy: `USER_ACTION_REQUIRED.md`.

## Kiến trúc (chi tiết: `ACCOUNT_ARCHITECTURE.md`)
- **Mỗi không gian một Room DB:**
  - Khách dùng `nghenhac.db` cũ;
  - mỗi tài khoản dùng `nghenhac_u_<sha256-10byte>.db`, cùng schema v3.
- **Dữ liệu dùng chung nằm ở DB Khách:** `download_tasks`, nhạc nhập qua SAF.
- **Prefs cá nhân có hậu tố `__<scope>`:** queue/snapshot, lịch sử tìm kiếm, cá nhân hoá, ánh xạ import.
- **Lyrics theo thư mục riêng.**
- Recommendation, Daily Mix, Smart Playlist, Wrapped và Stats tự động theo không gian vì đọc từ DB đang mở. Không sửa thuật toán; không sửa resolver stream/download.
- Ứng dụng chỉ lưu `mode` và `uid`. Phiên do Firebase SDK giữ; phiên chỉ được khôi phục khi SDK xác nhận đúng UID.

## Lỗi tìm thấy khi kiểm thử và đã sửa
- **Nghiêm trọng:** đăng xuất ghi đè queue của Khách.
  - Nguyên nhân: trạng thái đã đăng xuất dùng scope Khách để lưu snapshot.
  - Đã sửa: không có store khi `ready=false`.
  - Có test hồi quy; đã xác nhận lại trên UI.
  - Queue Khách trên máy bị ghi đè trong lần thử đầu đã được khôi phục từ bản sao lưu.
- **Giao diện:**
  - nút hộp thoại bị xếp chồng;
  - ô "Thời gian nghe" xuống dòng;
  - icon lỗi che nút hiện/ẩn mật khẩu.
- **6 cảnh báo lint mới:** đã sửa hết.

## Bảo mật
- Không lưu mật khẩu hoặc token thủ công; không log thông tin đăng nhập.
- Thông báo quên mật khẩu giống nhau dù email có tồn tại hay không.
- `app/google-services.json` đã được thêm vào `.gitignore` (trước task chưa có); lịch sử git không chứa file này.
- Báo cáo và log đã được quét: không có API key hay thông tin nhạy cảm.
- Không dùng Google Sign-In, SHA, Credential Manager, Firestore, Storage, Functions hay dịch vụ trả phí.

## Hồi quy
- `Task10SnapshotTest`, `Task12OfflineOwnershipTest`, `Task15B2FavoritesTest`, `Task08PersonalizationTest`, `Task07StatsTest`: PASS.
- `Task10RestorationTest` và `Task09ELocalFirstTest`: FAIL do thiếu fixture download vốn đã không có trong DB baseline trước 19A. Đây là phụ thuộc môi trường.

## Tài liệu
- `ACCOUNT_ARCHITECTURE.md`, `CHANGELOG.md`, `TEST_RESULTS.md`, `KNOWN_LIMITATIONS.md`, `USER_ACTION_REQUIRED.md`.
- `logs/`: build, lint, instrumentation, smoke, room-before và room-diff-final.
- `screenshots/`: 7 ảnh.
  1. Login
  2. Kiểm tra form đăng nhập
  3. Kiểm tra form đăng ký
  4. Tài khoản (Khách)
  5. Hộp thoại rời Khách
  6. Tìm SoundCloud
  7. Player SoundCloud native

Không commit, push hay release. Dừng tại TASK 19A.
