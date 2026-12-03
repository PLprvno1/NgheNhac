# TASK 19A – Việc người dùng cần làm

## 1. Chạy E2E Firebase live (bắt buộc để đóng mục BLOCKED)
Agent không được nhập mật khẩu vào Firebase Auth thật, nên bước này cần bạn tự thao tác trên emulator hoặc máy thật đã cài bản Demo.

- Dùng 2 email test riêng; không dùng mật khẩu của tài khoản thật.
- Không ghi mật khẩu vào báo cáo.

| # | Bước | Kỳ vọng |
|---|---|---|
| 1 | Mở app | Màn Đăng nhập (máy đang ở trạng thái chưa chọn không gian) |
| 2 | "Sử dụng không cần đăng nhập" | Home với dữ liệu cũ (Nghe gần đây, lịch sử tìm kiếm cũ) |
| 3 | Tài khoản → "Đăng nhập hoặc tạo tài khoản" → Tiếp tục → "Tạo tài khoản" → nhập tên, email A, mật khẩu ≥ 6 ký tự | Vào Home trống: 0 yêu thích, 0 playlist |
| 4 | Thả tim 1–2 bài, tạo playlist "Test A", phát một bài vài giây | Trang Tài khoản: Yêu thích ≥ 1, Playlist 1, có thời gian nghe |
| 5 | Tài khoản → Đăng xuất | Nhạc dừng, về màn Đăng nhập |
| 6 | "Tạo tài khoản" với email B | Home của B trống: không có favorite hay playlist của A, không có lịch sử tìm kiếm của A |
| 7 | Tài khoản → Chuyển tài khoản → đăng nhập A | Favorite, "Test A" và queue của A trở lại; nhạc **không tự phát** |
| 8 | Ở A: Tài khoản → "Nhập dữ liệu Khách" → Nhập | Toast báo số mục đã nhập; chạy lần 2 báo "Không có dữ liệu Khách mới để nhập." |
| 9 | Đóng app, bật chế độ máy bay, mở lại | Vẫn vào A, dùng được dữ liệu cục bộ |
| 10 | Đăng nhập sai mật khẩu; tắt mạng rồi đăng nhập | "Email hoặc mật khẩu không đúng." / "Không có kết nối mạng…" |
| 11 | (Tuỳ chọn) Quên mật khẩu với email A | Có email đặt lại mật khẩu từ Firebase |

## 2. Xoá tài khoản test sau khi kiểm
- Vào Firebase Console → project `nghenhac-d27a7` → Authentication → Users, rồi xoá 2 tài khoản test.
- Trên máy, DB của chúng (`nghenhac_u_*.db`) vẫn còn sau khi đăng xuất. Nếu muốn dọn, cần xoá thủ công bằng `adb shell run-as`, vì app không có nút xoá.

## 3. Firebase Console (kiểm tra cấu hình)
- Authentication → Sign-in method: **Email/Password = Enabled**.
- Nên bật **Email enumeration protection** (mặc định với project mới). App đã hiển thị cùng một thông báo cho trường hợp sai mật khẩu và email không tồn tại.
- Giữ gói **Spark**. App không dùng dịch vụ trả phí nào.

## 4. Repository
- `app/google-services.json` đã được thêm vào `.gitignore`. Agent đã chạy lệnh dưới đây ngày 2026-12-03 và **không thấy commit nào** chứa file này. Nên chạy lại trước khi push:

```powershell
git log --all --oneline -- app/google-services.json
```

- Nếu lệnh trả về commit, nên coi cấu hình đó là đã công khai và giới hạn API key trong Google Cloud Console.
- Không có commit hay push nào được thực hiện trong task này.
