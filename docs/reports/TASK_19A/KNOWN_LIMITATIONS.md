# TASK 19A – Giới hạn đã biết

1. **Chưa kiểm Firebase live (BLOCKED).** Chưa chạy đăng ký, đăng nhập, đăng xuất, quên mật khẩu và đổi tên trên Firebase thật. Lý do: agent không được nhập mật khẩu vào dịch vụ xác thực production. Phần tách dữ liệu đã được kiểm bằng UID giả. Người dùng cần chạy checklist trong `USER_ACTION_REQUIRED.md`.
2. **Dữ liệu chỉ lưu cục bộ, không có cloud sync.**
   - Đăng nhập cùng tài khoản trên máy khác sẽ thấy không gian trống.
   - Gỡ app hoặc xoá dữ liệu app sẽ mất dữ liệu của mọi tài khoản trên máy.
   - Đây là phạm vi của task: chỉ dùng Firebase Authentication.
3. **Chọn "Đăng nhập" khi đang ở Khách sẽ rời chế độ Khách.**
   - Màn Login không có nút "Quay lại Khách" riêng; người dùng bấm lại "Sử dụng không cần đăng nhập".
   - Queue Khách vẫn được khôi phục ở trạng thái tạm dừng.
4. **Nhập dữ liệu Khách bị gián đoạn có thể tạo playlist trùng.**
   - Bảng ánh xạ playlist được `commit()` ngay sau transaction. Nếu tiến trình bị kill đúng giữa hai bước, lần nhập sau có thể tạo thêm một bản playlist (có hậu tố "(Khách)").
   - Favorites, Links, Events và History vẫn không bị trùng nhờ khóa chính.
5. **Một số prefs giao diện dùng chung giữa các không gian:**
   - `library_filters` (tab hoặc bộ lọc Thư viện đang chọn), `favorite_filters`;
   - Equalizer (`local_equalizer`) là cấu hình toàn cục, không theo bài hay theo tài khoản.
6. **Metadata online trùng lặp giữa các DB.** Metadata của bài online (`local_tracks` với SoundCloud hoặc YouTube) được ghi riêng vào DB của từng không gian khi bài được yêu thích, nghe hoặc thêm vào playlist. Đây là dữ liệu nhỏ, cần để giữ khóa ngoại. File audio và bản tải không bị nhân bản.
7. **Không có chức năng xoá tài khoản.**
   - DB của các tài khoản từng đăng nhập vẫn ở trên máy sau khi đăng xuất, để lần đăng nhập sau khôi phục lại.
   - Xoá tài khoản Firebase không nằm trong phạm vi task.
8. **Email chưa xác minh vẫn dùng được và không có MFA**, đúng yêu cầu task.
9. **Đổi tên hiển thị cần mạng.** Khi offline sẽ báo lỗi mạng; tên cũ được giữ.
10. **Hai test hồi quy cũ phụ thuộc fixture download không còn trên máy:** `Task10RestorationTest`, `Task09ELocalFirstTest`. Đây là phụ thuộc môi trường, không phải hồi quy của 19A.
11. **File heartbeat của Firebase SDK.** `files/datastore/FirebaseHeartBeat…` do SDK tạo trong thư mục dữ liệu app; ứng dụng không điều khiển file này.
