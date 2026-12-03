# Giới hạn đã biết – TASK 15A

1. **Chỉ tải được bài có ánh xạ đã xác minh.** Hiện có 6 bài Scott Buckley (nguồn của nghệ sĩ) và 1 bài Open Goldberg (Free Music Archive). Mỗi ánh xạ mới phải được kiểm tra thủ công: giấy phép trên trang tác giả, `license`/`policy` trên SoundCloud, duration và SHA-1. Không có cơ chế tự phát hiện nguồn nghệ sĩ, vì trang tác giả chặn client không phải trình duyệt (HTTP 406) và tránh rủi ro ghép nhầm bản reupload.
2. **Không tải trực tiếp từ SoundCloud.** File gốc trên SoundCloud cần đăng nhập (401) hoặc bị uploader tắt tải. NgheNhac không có credentials SoundCloud. Đường file gốc trong Demo vẫn giữ để báo lý do chính xác.
3. **SHA-1 được ghim.** Nếu tác giả cập nhật file trên website, bản tải sẽ FAILED (`recording`) thay vì lưu file khác. Khi đó cần cập nhật catalog.
4. **Artwork lưu riêng.** Ảnh bìa không nhúng vào MP3 (để giữ file của tác giả nguyên vẹn), nên ứng dụng khác đọc MediaStore sẽ không thấy ảnh bìa. Trong NgheNhac, ảnh hiển thị ở Offline Library, player và notification. Snapshot hàng đợi không lưu `file:` artwork; khi mở lại app, ảnh được lấy lại từ thư viện.
5. **Lý do từ chối hiển thị khi bấm.** Thẻ Search chỉ biết trước bài có ánh xạ ("Tải được…"). Lý do từ chối cụ thể (tắt tải, cần đăng nhập) chỉ có sau khi bấm Tải xuống, vì phải hỏi SoundCloud (Demo).
6. **Thiếu dung lượng** và **thiết bị thật** chưa được kiểm thử (xem TEST_RESULTS).
7. Một test E2E legacy (`Task12AFlowTest`) thỉnh thoảng lỗi focus cửa sổ của Espresso, rồi đạt khi chạy lại.
