# Quy tắc thống kê và đối chiếu

Dùng nguyên ListeningStatistics/LibraryDao.statsRows():

- Lượt = qualified, không phải số lần nhấn Play.
- Thời gian = listenedMs thực đã lưu, gồm phần nghe chưa qualified.
- Event đang mở lấy checkpoint; legacy listening_history không vào phép đếm.
- Event qua nửa đêm thuộc ngày bắt đầu.
- Range 7/30 ngày dùng midnight và Calendar theo timezone thiết bị; YEAR từ 01/01 đến now; ALL dùng toàn kỳ.
- Top theo lượt, sau đó thời gian, cuối cùng TrackKey/artist key. Tối đa năm, không lấp đủ năm bằng dữ liệu giả.
- Artist trống không có Top Artists. Gộp hoa thường/khoảng trắng, không bỏ dấu.
- Ngày hoạt động tính các ngày có thời gian dương. Ngày nghe nhiều nhất lấy tổng thời gian theo ngày; bằng nhau chọn ngày sớm hơn.
- Màn hiển thị cả khoảng kỳ và ngày đầu thực sự ghi nhận trong kỳ.

Đối chiếu trên Room đang dùng của Pixel_4 (Asia/Bangkok), sau smoke local: **561452 ms, 6 qualified plays, 2 tracks và 1 artist qualified**. Statistics UI: **09:21 / 6 / 2 / 1**. Wrapped: **9.4 phút / 6 lượt**.

Top tracks cùng SQL: Bach · Prelude and Fugue BWV 846: **4 lượt, 289409 ms**; 05B A - Hoang hon: **2 lượt, 205430 ms**. Các phần nghe không qualified vẫn góp vào tổng, nên tổng top không bắt buộc bằng tổng nghe.

Dữ liệu này có từ các lần phát thật trên Emulator, gồm các file thử của TASK trước còn trong thư viện. TASK 08 không chèn event tổng hợp vào DB sử dụng. Dữ liệu synthetic chỉ nằm trong unit test và Room in-memory.

Screenshot trước smoke MP3 cuối từng hiển thị 9.3 phút; các ảnh Wrapped cuối đã chụp lại thành 9.4 phút. Log verify ghi cùng snapshot SQL/UI. Không cộng playback SoundCloud/YouTube vào tracker native.
