# TASK 20 – Giới hạn còn tồn đọng

## Nghiệm thu

1. **Firebase live: BLOCKED.** Chưa có bằng chứng đăng ký, đăng nhập, quên mật khẩu hay đổi tên trên Firebase thật. Logic tách dữ liệu đã kiểm bằng UID giả.
2. **Chỉ kiểm trên emulator.** Điện thoại thật, Bluetooth/tai nghe phần cứng, phát nhiều giờ, pin: NOT_TESTED.
3. **Test legacy còn fail (không phải lỗi sản phẩm):**
   - `Task10FeaturesTest` (1 case), `Task10NativeTest` (2 case), `Task10RestorationTest`, `Task09ELocalFirstTest`: cần fixture download YouTube cũ không còn trên máy.
   - `Task12AActionsTest` (2 case): kỳ vọng cũ hoặc flaky do animation.

## Nguồn nhạc và phát hành

4. **SoundCloud native và tải YouTube/SoundCloud** dùng API nội bộ không chính thức (qua yt-dlp). Chỉ dành cho Demo debug, có thể ngừng hoạt động khi nhà cung cấp thay đổi. **Ứng dụng chưa đủ điều kiện phát hành công khai.**
5. **YouTube** chỉ phát foreground qua IFrame, không phát nền và không ghi thống kê nghe.
6. **SoundCloud trên Standard:** mở Widget (bản debug) hoặc mở ngoài app; không phát nền, không tải.
7. **Tìm SoundCloud** phụ thuộc credit Tavily; **tìm YouTube** phụ thuộc quota Data API.
8. **APK debug chứa API key demo** trong `BuildConfig`. Không đăng công khai; bản production cần backend proxy.
9. **Không có bản release ký số;** APK bàn giao là debug.

## Dữ liệu và tài khoản

10. Dữ liệu chỉ lưu trên máy: không có Cloud Sync hay backup. Gỡ app hoặc xoá dữ liệu sẽ mất dữ liệu mọi không gian.
11. Không có chức năng xoá tài khoản; DB của tài khoản cũ vẫn ở trên máy.
12. Nhập dữ liệu Khách bị kill giữa chừng có thể tạo playlist trùng có hậu tố "(Khách)" (TASK 19A).
13. Equalizer, `library_filters`, `favorite_filters` là cấu hình dùng chung cho mọi không gian.

## Giao diện và hiệu năng

14. Một số điểm UI nhỏ từ TASK 18A còn giữ nguyên:
    - tên file dài không có khoảng trắng bị ngắt giữa từ;
    - toolbar màn phụ chưa thống nhất căn lề;
    - nút "Về NgheNhac" nằm sát mép dưới màn Cài đặt (phải cuộn).
15. Số liệu hiệu năng (TASK 18B) đo trên emulator với APK debug, chưa đại diện cho máy thật.
