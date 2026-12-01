# Giới hạn còn lại
1. SoundCloud Widget vẫn debug/foreground, phụ thuộc provider, nội dung và mạng; YouTube là video IFrame chính thức. Không có native audio-only YouTube mới hoặc tải trực tiếp mọi bài.
2. Debug APK vẫn có API key build-time từ cấu hình local theo kiến trúc sẵn có. Không đưa key vào report/ZIP; không biến đây thành thiết kế production bảo mật khóa. Không thêm backend.
3. Startup không cải thiện trong single sample; chưa có benchmark nhiều lần, leak test hay thử thư viện lớn. Cache RAM8MiB không đảm bảo mọi thiết bị ít bộ nhớ.
4. Sáu lint warnings: Fragment version mới (không nâng vì polish), hai WebView bậtJS cần cho official embeds, merge-root attribution layout, nested weights YouTube cũ, ID guideline chỉ có landscape. Main chỉ đọc guideline trong nhánh landscape; portrait đã chạy thật. Không suppress hàng loạt.
5. TalkBack thực, thiết bị thật, API24/ARM runtime, tablet/RTL/font2.0, storage-full/revoked URI/network error matrix chưa thử. Không tuyên bốPASS.
6. Không chạy xóa playlist/history/file để làm đẹp empty state. Original fixtures/tên file07B vẫn hiện như dữ liệu người dùng; debug entry tách riêng.
7. Không làm lại download/tracker/recommendation. Các giới hạn engine nguồn trước đây giữ nguyên. Không thêm tính năng bắt buộc mới như swipeWrapped/loading skeleton nếu không có trạng thái cần.
8. Một request Tavily thật dùng1credit free; không chứng minh mọi query trả đúng hay mọi trang SoundCloud còn tồn tại.
9. Sau demo có thêm bookmark và mộtMP3/job chuyển đổi cùng bảnOGGdemo; event nghe tăng do kiểm thử thực. Không xóa originals; output metadata trùng bản thu cũ là hợp lệ, TrackKey khác nhau.
10. Working tree có nhiều thay đổi từ TASK trước; không commit/push hoặc quy toàn bộ git diff là TASK09.

11. Emulator headless/no-audio: xác nhận pipeline/playback, chưa kiểm âm thanh qua loa vật lý. UIAutomator dump có thể timeout/collision; không dùng lỗi shell để kết luận app crash.
