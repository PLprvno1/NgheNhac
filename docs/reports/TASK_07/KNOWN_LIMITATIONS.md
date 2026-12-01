# Giới hạn đã xác định

- **BLOCKED** · Android AudioFX Visualizer trên Pixel_4 cho trạng thái khởi tạo thành công nhưng không đo được đỉnh fixture 220 Hz khi chạy riêng. Đường PCM trên cùng ExoPlayer cung cấp hình ảnh và FFT.
- **PARTIAL** · Equalizer đã đọc và ghi band thực. Đo đáp tuyến tại đầu ra vật lý và nghe thử có đối chứng cần thiết bị phù hợp.
- **NOT_SUPPORTED** · SoundCloud Widget, YouTube IFrame và fixture streaming debug cũ nằm ngoài phạm vi Audio Tools/Listening Statistics. Đường dự phòng chỉ phân tích PCM 16-bit mà audio sink cung cấp.
- **NOT_TESTED** · Điện thoại thật, chế độ ngủ sâu và tác động của các route Bluetooth/USB. Khi Android chấm dứt service, timer mất cùng tiến trình. Timer không dựa vào exact alarm.
- Trình nghe chỉ lưu tổng thời gian của mỗi event. Toàn bộ event qua nửa đêm được tính vào ngày bắt đầu. Metadata nghệ sĩ là dữ liệu thư viện sẵn có.
- BassBoost riêng và fade-out nằm ngoài phần triển khai. Pixel_4 có công bố BassBoost, còn chế độ Bass Boost của app là preset Equalizer.

