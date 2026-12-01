# Kết quả kiểm thử TASK 07

Smoke test trên Pixel_4, API 37, debug. Fixture WAV 45 giây gồm tone 220 Hz, tone 1760 Hz và im lặng. Số đo tần số FFT làm tròn theo độ phân giải của cửa sổ. Việc đối chiếu Room dùng dữ liệu phát fixture thật do Media3 ghi.

| Hạng mục | Trạng thái | Kết quả quan sát |
|---|---|---|
| Assemble, unit, lint | PASS | Debug APK và APK instrumentation build được. Unit 33/33. Lint 0 lỗi, 15 cảnh báo. |
| Instrumentation và migration | PASS | 6/6 trên Pixel_4, gồm hồi quy Media3 và migration Room 1 → 2. |
| Equalizer preset, chỉnh band, lưu cấu hình | PASS | 5 dải 60 Hz, 230 Hz, 910 Hz, 3,6 kHz, 14 kHz. Gain −15 đến +15 dB. EDM đọc lại +6, +3, −1, +3 và +5 dB. Chỉnh band 60 Hz sang −11 dB, chuyển Tùy chỉnh, chạy lại app vẫn bật và giữ preset. |
| BassBoost API | PARTIAL | AudioEffect liệt kê effect. Dùng preset Bass Boost, chưa đo strength effect riêng. |
| Android Visualizer AudioFX | BLOCKED | Trên Pixel_4, thử riêng AudioFX cho phổ phẳng khi tone phát. |
| Visualizer PCM và runtime opt-in | PASS | Đỉnh đo 215 và 1765 Hz, waveform có dữ liệu, đoạn im lặng yên. Capture dừng khi Pause hoặc rời màn, Resume giữ vị trí. Ba chế độ có ảnh trực tiếp. Từ chối quyền vẫn có thể nghe nhạc. |
| Timer theo phút và đến cuối bài | PASS | Deadline thực nghiệm ngắn ở 2x, có Pause/Resume trong lúc đếm. Xác nhận ranh giới tự nhiên với Repeat One và hàng đợi nhiều mục. Next và chuyển nguồn hủy đúng, chip và sheet đồng bộ. Khi Force Stop, mở lại ở trạng thái pause với queue cũ và không có timer. |
| Thống kê với Room cô lập | PASS | Event đủ 30 giây, bài ngắn đạt, lượt lặp, event ngắn chưa đạt, checkpoint đang mở, close sau gián đoạn, legacy, xóa lịch sử và chuẩn hóa tên. Unit test cho 7/30/toàn kỳ, ngày trống, múi giờ DST, bỏ nghệ sĩ thiếu tên, xếp hạng ổn định và event xuyên nửa đêm. |
| Thống kê đối chiếu dữ liệu nghe thật | PASS | 7 ngày có 235901 ms và 2 lượt đủ từ Room v2. UI hiển thị 03:55 và 2 lượt, 1 bài và 1 nghệ sĩ đã nghe đủ. Trong tổng đó, WAV kiểm thử có 10 event và 40905 ms. |
| Local, Mini, Playlist Play All, Queue, Lyrics, Snapshot | PASS | Smoke UI trên playlist có sẵn. Instrumentation TASK 05C kiểm tra tốc độ, seek, Audio Focus, Lyrics khi xoay và chuyển bài. |
| Dynamic Color và Dark/Light | PASS | Cùng ảnh bìa local, bật/tắt màu động làm đổi điểm màu nền Full Player. Hai chế độ Sáng/Tối được áp dụng trong Cài đặt. |
| SoundCloud Search, Widget và bookmark | PASS | Tavily trả HTTP 200 trong gói miễn phí. Widget báo vị trí 3499 ms và Android có luồng media đang phát. Đã lưu kết quả, thấy trong Thư viện và bỏ liên kết thử nghiệm. |
| YouTube Search và IFrame | PASS | Tìm kiếm HTTP 200. IFrame hiển thị trạng thái đang phát và Android có luồng media đang phát. |
| Điều kiện ngoài lab | NOT_TESTED | Điện thoại thật, đáp tuyến vật lý, hệ thống ngủ sâu, Bluetooth/USB. |

Ảnh ADB và log tóm tắt nằm trong thư mục báo cáo.

