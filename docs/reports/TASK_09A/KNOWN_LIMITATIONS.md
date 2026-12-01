# Giới hạn
1. Resolver chỉ duyệt đúng một bản ghi CCC. Không phải downloader mọi URL; thêm nguồn cần xác minh riêng, không bật generic extractor.
2. Direct YouTube/SoundCloud vẫn BLOCKED. Hai mapping cũ dùng file độc lập đã có quyền; không chứng minh tải stream nền tảng. Không EJS/token/cookie/challenge/DRM.
3. Opt-in tăng khoảng40 MiB APK và38 MiB PSS trong mẫu khởi tạo; giữ ngoài build thường.
4. Cancellation bỏ kết quả, không kill CPython. DNS/native initialization/socket đang chờ có thể tiếp tục; deadline UI40s không đảm bảo worker đã dừng. Metadata request12s/queue bounded.
5. Chỉ nguồn URL ổn định, không hỗ trợ signed query/expiry/header đặc biệt, HLS/DASH/merge streams/playlist/live. Size/codec hint không là bằng chứng file thật.
6. Sau process death, descriptor RAM mất; file completed vẫn nghe được. Job gián đoạn giữ recovery cũ; mở tool để resolve lại trước retry nếu không còn địa chỉ.
7. Attribution sidecar giữ canonical/license, không nằm trong Room hay sửa byte MP3. Chưa có UI quản lý/xóa sidecar theo từng job; dung lượng nhỏ, không chứa credential/locator.
8. DNS check không pin IP xuyên toàn kết nối; chưa audit mọi rebind/network failure. Redirect ngoài miền/path đã duyệt bị từ chối ngay cả khi một mirror mới có thể hợp lệ.
9. ARM64/điện thoại thật/API24 runtime/trang16 KB thực/loa vật lý/chế độ mạng bất thường chưa thử. ELF và packaging không thay runtime test.
10. Non-MP3 conversion hồi quy bằng fixture encoder thật; không có live CCC non-MP3 mới.
11. Lint clean cuối5 warnings và warning annotation J2ObjC còn được ghi; không upgrade ngoài scope. Không stress/leak/large-library test.
12. Các lần timeout/assertion của harness được giữ trong log và giải thích; không đổi chúng thành PASS giả. Sáu ảnh chính; progress riêng chưa có screenshot.

Không có yêu cầu người dùng gửi cookie/token/key hoặc cung cấp “xác nhận YouTube” giả. Không tạo ZIP, không TASK10.

SC playlist transition không có ca live riêng trong TASK09A; giữ source cũ, đã smoke track đơn. Thử đổi video/capability và fault injection generation không được diễn giải thành kiểm thử mọi playlist nền tảng.
