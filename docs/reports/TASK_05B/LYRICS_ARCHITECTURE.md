# Kiến trúc Lyrics

`LyricsParser` tạo `LyricsDocument` có định dạng, nguồn, metadata, offset và dòng lời. Dòng LRC có timestamp, dòng TXT chỉ có nội dung. Activity biểu diễn trạng thái chưa có, đang tải, lỗi, bản đồng bộ và bản văn bản. Adapter và thành phần phân tích màu dùng chung cho trải nghiệm Full Player.

`LyricsRepository` đọc/ghi đĩa trên một executor tuần tự. Mỗi TrackKey lưu trong một file JSON riêng, tên là SHA-256 của storage key. File lưu định dạng, nguồn FILE hoặc PASTE, thời điểm cập nhật, offset và nội dung gốc. `AtomicFile` giữ dữ liệu trước đó nếu lần ghi thất bại. Lưu riêng trong vùng private của app, không đổi Room hoặc Playback Snapshot. Import và dán chỉ thay bản đã lưu nếu văn bản mới qua bước kiểm tra. Khi thay file, offset thủ công bắt đầu lại từ 0 để căn từng phiên bản. Thao tác xóa chỉ áp dụng cho bản sao nội bộ.

Storage Access Framework mở tệp qua trình chọn của Android. Lựa chọn được gắn với TrackKey tại thời điểm bắt đầu, nên việc tự chuyển bài trong lúc chọn file không thể gán file vào bài mới. Kết quả đọc có mã yêu cầu và chỉ hiện vào bài hiện tại. Sau khi chép nội dung, ứng dụng đọc bản riêng, không phụ thuộc tệp gốc hay quyền đọc lâu dài.

`NativePlayback` cung cấp vị trí và seek có kiểm tra media ID hiện tại, khả năng tua và thời lượng đã biết. Activity nghe state Media3 và đọc vị trí thực mỗi 125 ms trong thời gian phát khi Lyrics đồng bộ đang hiển thị. Dừng vòng đọc khi đóng màn hoặc Pause. Tìm dòng bằng tìm kiếm nhị phân, sau đó cập nhật các hàng đang hiển thị bị thay trạng thái. Kéo bằng tay ngắt cuộn theo lời tới khi bấm **Về dòng đang phát** hoặc chọn một dòng để tua.
