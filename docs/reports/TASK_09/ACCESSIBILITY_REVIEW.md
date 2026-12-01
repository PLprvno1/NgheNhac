# Accessibility và responsive
| Kiểm tra | Kết quả |
|---|---|
| Dark/Light/System |PASS trên Emulator; ảnh Light và Settings thực |
| Portrait320dp + font1.3 |PASS Home cuộn tới Wrapped, Search/IME, Library, Downloads, Settings, personalization, Player |
| Theme3lựa chọn ở font lớn |PASS chuyển dọc khi width<360dp hoặc fontScale>1.15; không cắt nhãn |
| Wrapped font lớn |PASS span tương đối, trang/preview được mở thật |
| Landscape |PASS Search còn nút tìm và viewport kết quả280px; Library/nav/Mini, Full Player controls cuộn tới được |
| Animation0 |PASS thao tác tiếp tục; khôi phục cấu hình |
| Touch handle |PASS instrumentation tap/drag/performClick |
| Icon labels/decorative covers |Source review; dùng contentDescription/state hiện có, ảnh trang trí bỏ đọc lặp |
| TalkBack thực trên máy |NOT_TESTED |
| Font2.0, RTL, tablet/foldable, điện thoại thật |NOT_TESTED |

Lỗi swipe trong một lần script chạy font lớn xuất phát từ điểm bắt đầu nằm trên Mini Player. Đã chuyển điểm swipe vào nội dung và kiểm tra lại; không coi đó là lỗi cuộn đã xác nhận. Lỗi landscape Search quan sát trực tiếp được (chrome chiếm viewport) đã sửa bằng qualifier layout-land.

Đã loại bốn cảnh báo click/touch qua DragHandleView và performClick đúng semantics; không suppress hàng loạt. Không tuyên bố chứng nhận WCAG toàn ứng dụng hoặc mọi contrast trên vùng ảnh/dynamic palette.
