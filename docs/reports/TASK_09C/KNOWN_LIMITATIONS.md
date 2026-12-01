# Giới hạn đã biết

- PASS là một ca kỹ thuật thực tế, không phải cam kết tải toàn bộ YouTube. Chưa có xác nhận riêng từ YouTube cho extractor; quyền CC0 của bản ghi không tự cấp mọi quyền truy cập dịch vụ.
- Không có EJS/JS runtime. Video chỉ cung cấp cipher/n challenge, DRM, yêu cầu tài khoản/PO token hoặc bị từ chối truy cập sẽ dừng, không tìm bài khác hoặc thử cơ chế vượt giới hạn.
- M4A/AAC được chọn trong ca này là mp4a.40.5. Encoder tạo MP3192 kbps, không làm tăng chất lượng nguồn AAC thấp hơn. Chưa bảo đảm chọn bitrate nguồn cao nhất khi extractor process=False không điền abr.
- Locator ngắn hạn chỉ trong RAM, không resume qua process death bằng locator đã lưu. Job lỗi/hết hạn cần mở video và resolve lại; retry trong manager không được hứa tự cấp URL mới.
- Bản thường không kèm Python; bản debug cần hai opt-in flags. Release giữ resolver tắt.
- Chỉ kiểm x86_64 Android37, chưa kiểm arm64/device/minSDK.
- Không kiểm được loa thật vì emulator no-audio. Chứng cứ playback gồm file hợp lệ, Media3 state/position và notification.
- Deadline40s không kill CPython; giới hạn worker/queue và metadata timeout giảm ảnh hưởng.
- Kiểm DNS public trước kết nối không phải cơ chế pin IP hay một cuộc audit mạng đầy đủ.
- Không tự phát hiện/khẳng định giấy phép từ title. Extractor của ca này trả license=null; giao diện giữ nhắc người dùng chỉ tải khi có quyền, không tự gắn CC0 cho mọi video.
