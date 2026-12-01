# TASK 05C · Điều khiển phát và nghe liên tục

NgheNhac có tốc độ 0.5x–2.0x và tua ±10 giây cho nhạc cục bộ. Các nút cùng điều khiển Media3 từ Full Player và Lyrics. Khi mở lại ứng dụng, snapshot giữ bài, vị trí, hàng đợi, Shuffle và Repeat, rồi chờ người dùng bấm phát ở 1.0x.

Queue hiển thị mục hiện tại và thứ tự sắp phát. Kéo thả, chọn mục, xóa có xác nhận và Shuffle dùng Timeline cũ. YouTube có danh sách phiên trong shell cạnh hoặc bên dưới IFrame. SoundCloud hiển thị tên playlist, bài hiện tại và vị trí trong danh sách. Lượt kiểm tra tiếp tục playlist khôi phục đúng mục sau khi bấm Play.

Đã kiểm thử trên Pixel_4 API 37. Hai phép đo xác nhận tốc độ thực. Lyrics tiếp tục đồng bộ khi tua, phát nhanh, xoay, Repeat One và tự chuyển từ bài có LRC sang bài có TXT hoặc chưa có lời. Kiểm tra thiết lập Audio Focus, tạm dừng giữa các nguồn và khôi phục snapshot vừa dùng các luồng app thật, vừa dùng instrumentation cho hành vi của Media3. Các phép đo playback không phát sinh dịch vụ trả phí.

Nguồn nhúng giữ giới hạn foreground và provider hiện có. **YouTube Shuffle/Repeat** và **Mini Player cho nguồn nhúng** ở trạng thái NOT_SUPPORTED. Xem phạm vi kiểm chứng chi tiết trong [kết quả kiểm thử](TEST_RESULTS.md) và tám ảnh trong [screenshots](screenshots/).
