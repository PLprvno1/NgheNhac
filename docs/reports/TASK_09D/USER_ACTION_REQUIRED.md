# Điều kiện tiếp tục và cách tái tạo

## Blocker cần giải quyết
Để nghiệm thu SoundCloud→MP3 thật, cần một bài mà uploader cho tải và một phương thức truy cập original download được SoundCloud cho phép đối với ứng dụng/tài khoản. Chỉ giấy phép nội dung không giải quyết401 của endpoint.

Trong giới hạn không credential/account flow hiện tại, chưa có nguồn original được xác nhận trả locator cho phép tải. Nếu SoundCloud yêu cầu đăng nhập, cần thiết kế/tích hợp luồng xác thực chính thức được cấp quyền trước khi thử lại. Không cần và không yêu cầu gửi cookie, token hoặc mật khẩu cho Codex. Không tự tạo giấy xác nhận quyền.

Không thay bài bằng FMA/Wikimedia/CCC/website tác giả và không mua dịch vụ để tính PASS. TASK09D dừng tại báo cáo này, không tự triển khai task tiếp theo.

## Debug build
Bản opt-in đã cài trên emulator user0; UI và file cũ được giữ. Để build đúng chế độ trên máy hiện tại (JDK17/SDK cục bộ):
```powershell
.\gradlew.bat --offline -PpythonResolver=true -PyoutubeDirectResolver=true -PsoundcloudDirectResolver=true -PresolverBuildPython=C:/Users/holon/AppData/Local/NgheNhacBuild/task09a/python313/tools/python.exe :app:assembleDebug
```
Build thường không bật flag vẫn giữ đường trước đó. Không sửa API key/Google Cloud.

## Thử trên giao diện
Mở bài SoundCloud → nhấn Tải MP3. App lấy current permalink qua Widget. Nếu download disabled thì báo người đăng chưa bật tải; nếu original401 thì báo cần đăng nhập/phương thức chưa hỗ trợ. Không có thông báo Đã tải hoặc file MP3 mới trong hai ca đã kiểm.

Các test live được bảo vệ bằng argument task09d=true. Task09DSoundCloudTest#soundCloudOriginalDownloadOnAndroid dùng Hiraeth mặc định; argument task09dPage có thể chọn permalink khác. Method trả OK khi xử lý BLOCKED chính xác, nên luôn đọc SC_END_TO_END và kết quả JSON trước khi kết luận file thành công. Nhánh PASS yêu cầu row mới, output MediaStore, chuyển đổi192 khi cần và phát offline; nhánh đó chưa đạt với SoundCloud.

Không reset Room hoặc xóa nhạc để chạy lại. Không cần hành động thêm cho các kiểm tra hồi quy đã đạt.
