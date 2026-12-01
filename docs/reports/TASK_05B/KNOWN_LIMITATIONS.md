# Giới hạn

- Đồng bộ theo dòng cho local Media3. Enhanced LRC theo từ, lyrics từ metadata nhúng và đồng bộ cho Widget hoặc IFrame chưa được hỗ trợ.
- LRCLIB chưa tích hợp, xem khảo sát riêng về quyền sử dụng và độ khớp. App chỉ dùng file chọn hoặc văn bản đã nhập.
- Thông số bitrate và sample rate phụ thuộc dữ liệu có thật từ Media3. MIME dự phòng lấy từ content provider khi có giá trị audio.
- Bản riêng gắn TrackKey (gồm URI). Khi nhập lại cùng bản nhạc bằng URI khác, app coi đó là bài riêng. Lời tồn tại qua khởi động lại app, còn xóa dữ liệu ứng dụng sẽ xóa vùng lưu riêng.
- Pixel_4 là môi trường smoke test. Đầu ra loa vật lý và nhiều kích thước thiết bị chưa được kiểm tra.
