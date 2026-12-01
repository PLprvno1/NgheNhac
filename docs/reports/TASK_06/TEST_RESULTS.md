# Kết quả kiểm thử TASK 06

Pixel_4 API 37, bản debug cài đè. Dùng fixture MP3 và Lyrics tổng hợp của TASK 05B, cùng ảnh thẻ tự tạo và database schema 1 riêng cho migration.

| Hạng mục | Trạng thái | Minh chứng |
| --- | --- | --- |
| Build và lint | PASS | assembleDebug, testDebugUnitTest, lintDebug và assembleDebugAndroidTest. 28 unit test, lint 0 lỗi và 15 cảnh báo |
| Migration và Room | PASS | Instrumentation mở schema 1 lên 2, giữ tracks, Favorites, history, hai playlist, position và mục trùng. Từ chối FK sai. Cài cập nhật trên emulator giữ 3 bài và 3 mốc từng nghe, 0 event khi chỉ khôi phục |
| Tạo, thêm nhiều bài, sửa và ảnh | PASS | Tạo playlist từ giao diện, thêm A/B, thấy collage, đổi tên và mô tả, chọn ảnh qua SAF, đọc được ảnh từ bảng cover |
| Thêm vào playlist | PASS | Bottom Sheet hiển thị bài và số lượng thật. Thêm mục thứ ba vào playlist từ menu bài cục bộ. Full Player tạo playlist với đúng bài đang phát và báo các mục đã có |
| Kéo thả, Play All, Shuffle Play | PASS | Kéo từ A/B thành B/A. Play All dùng đúng thứ tự mới. Shuffle bật trên Queue snapshot Media3. Force Stop vẫn có cùng playlist, thứ tự và ảnh |
| Favorite và tìm kiếm | PASS | Thêm, bỏ và khôi phục Favorite trên các màn khác nhau. Full Player đồng bộ nút tim. Mở Yêu thích và tìm được bài theo tên. Tìm “dem sai” gọi danh sách playlist cục bộ |
| Listening Events thực | PASS | Lượt thử ở 2.0x tăng 3.666 ms nghe thật đối với 6.576 ms nội dung. Pause, seek và chờ tiếp giữ nguyên số mili giây |
| Clear History và dữ liệu liên quan | PASS | Trong DB test, clear xóa cả history/event, checkpoint cũ không tạo lại event. Playlist và Favorite giữ nguyên. |
| Lịch sử, Continue Listening và Lyrics | PASS | History hiện nhóm ngày có dữ liệu vừa nghe. Continue phát lại đúng entry trong snapshot tại 71.995 ms. Lyrics cũ vẫn đọc được |
| Repeat One và tự chuyển trên Media3 | PASS | Instrumentation hồi quy tốc độ, Rotate, Repeat và EOS đạt. Room có event hoàn tất REPEAT và AUTO_NEXT từ playback thật |
| Giao diện Tối và Sáng | PASS | Đổi sang Sáng trong Cài đặt, Thư viện tiếp tục đọc dữ liệu. Đã đưa emulator về Tối |
| Tìm kiếm bỏ dấu | PASS | Unit test chuẩn hóa dấu tiếng Việt và chữ đ. Tìm ở runtime xác nhận danh sách cục bộ lọc khi gõ và về danh sách sau khi xóa |
| Xóa mục và xóa playlist khi phát | PASS | Xóa một mục của playlist thử, phát mục còn lại rồi xác nhận xóa playlist. Android vẫn phát, cùng queue và entry ID. Track và Favorite giữ nguyên |
| Bookmark SoundCloud | PASS | Tavily tìm bài, lưu bằng nút bookmark, Force Stop vẫn thấy. Mở permalink qua oEmbed, Widget sẵn sàng và tiến tới 3.612 ms. Bỏ lưu thành công |
| Bookmark YouTube | PASS | Data API trả kết quả, lưu video ID có hạn 30 ngày. Sau Force Stop, IFrame chính thức phát video đã lưu. Bỏ lưu thành công |
| Điều kiện ngoài smoke | NOT_TESTED | Chờ đủ 30 ngày trên thiết bị và gây buffering thực bằng lỗi nguồn. Quy tắc thời hạn và đo thời gian khi isPlaying=false được kiểm tra trong mã và test |

[Log build và migration](logs/gradle-migration.log) · [Log smoke đã lọc](logs/pixel4-smoke.log)
