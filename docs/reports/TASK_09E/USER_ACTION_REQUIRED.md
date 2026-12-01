# Bàn giao và điều kiện sử dụng

Bản demo mặc định không cần nhiều Gradle flag. Sync Gradle một lần sau thay đổi settings/build output, rồi chạy debug bình thường hoặc tools/build-debug.ps1 -Install. Đường APK đúng và cấu hình gọn ở FINAL_BUILD_CONFIGURATION.md. Dùng cấu hình API key hiện có; không cần nhập lại key.

YouTube: mở video có quyền tải, nhấn Tải MP3, xác nhận; tiến độ trong Download Manager. Đã tải thì nút mở file offline. Retry từ Manager xác định lại locator theo cùng ID; hủy không tạo job từ kết quả cũ đến muộn.

HTTPS: nhập URL file HTTPS ổn định được phép tải trong Manager. URL có query/signed credential không được nhận như file độc lập; platform locator chỉ đi qua resolver tương ứng.

SoundCloud: Widget nghe online và playlist vẫn dùng bình thường. Khi original cần login hoặc uploader tắt download, app giải thích unavailable. Để tiếp tục nghiệm thu cần app/nguồn/phương thức truy cập được SoundCloud cho phép; không gửi cookie, token hoặc mật khẩu thủ công. Chưa có bước xác thực phù hợp được triển khai, không mua gói để hoàn thành bài.

Hai bản YouTube mới được giữ trong Music/NgheNhac và Nhạc đã tải; không xóa nhạc cũ để chạy lại test. Ca fresh-download yêu cầu source chưa có trước test; không chạy lại rồi tính file cũ là kết quả mới.

Không cần reset app/database. Không ZIP, release/AAB, commit/push hoặc task tiếp theo. Các điều kiện còn thiếu và phạm vi chưa kiểm nằm trong KNOWN_LIMITATIONS.md.
