# Khả năng phát và điều khiển

| Khả năng | SoundCloud debug |
| --- | --- |
| Audio foreground | **PASS** với nội dung công khai được phép phát. Widget vẫn hiển thị nguồn và ảnh bìa |
| Track và playlist | **PASS** phát từ permalink. Widget quản lý index và danh sách tuyển chọn chỉ mở các permalink đã thử |
| Play/Pause và Seek | **PASS**. Android gọi `toggle` và `seekTo`. Vị trí thực được đọc qua callback và sự kiện Widget |
| Phát trọn / preview | **PASS** kiểm chứng cả hai trường hợp. Tua gần cuối và FINISH xác nhận trọn bài với tám mẫu. Một bản live chỉ phát khoảng 30 giây |
| Media3 | Dùng cho nhạc thiết bị. SoundCloud Widget hoạt động trong WebView riêng |
| Mini Player native, MediaSession và notification | **NOT_TESTED** cho SoundCloud. Kiến trúc PoC không gắn WebView vào MediaSessionService |
| Phát nền | **NOT_TESTED** như một tính năng phát tiếp. PoC chủ động hủy Widget khi mất foreground |
| Tìm kiếm | Mở tìm kiếm SoundCloud chính thức. REST tích hợp trong app ở trạng thái **BLOCKED** do thiếu thông tin xác thực hợp lệ |

Tab Home, Search và Library thuộc luồng NgheNhac chính. Sử dụng đường về Thư viện hoặc chuyển task sẽ rời Activity SoundCloud, nên việc chuyển tab sau đó diễn ra khi Widget đã được tháo. Phát lại SoundCloud cần quay về màn debug và bấm Play.
