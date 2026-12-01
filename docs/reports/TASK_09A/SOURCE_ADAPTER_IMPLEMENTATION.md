# Adapter và validation
## Phạm vi được duyệt
Chỉ https://media.ccc.de/v/gpn21-6-lightningtalks, identity gpn21-6-lightningtalks, authorization reference CCC:GPN21:6:CC-BY-4.0. Reference ánh xạ nguồn/giấy phép đã kiểm chứng, không phải token truy cập.

Trang nguồn nêu CC BY4.0 và cung cấp MP3/Opus; thử nghiệm chọn MP3. Metadata thực: Lightningtalks/Sarah/2635 giây; codec hint mp3. [Nguồn/giấy phép](https://media.ccc.de/v/gpn21-6-lightningtalks)

Không hardcode direct media URL trong module resolver hoặc catalog để đánh dấu PASS. Python lấy url từ format do CCCIE trả; URI trong các test descriptor chỉ phục vụ boundary test, không là dữ liệu live.

## Java kiểm lại
Đúng request UUID/generation, canonical identity/reference/license, ID extractor số; title/creator không control characters và giới hạn180ký tự; format allowlist, codec hint giới hạn; descriptor không được tự mang header/expiry/size không hỗ trợ.

Locator khởi đầu chỉ HTTPS cdn.media.ccc.de dưới cây sự kiện GPN21 và marker gpn21-6. Reject userinfo, query/fragment, port khác443. Download redirect chỉ chấp nhận host con chính thức của media.ccc.de với **cùng raw path**. Mỗi endpoint qua DNS public-address check, có timeout, tối đa4redirect, giới hạn200 MiB và kiểm MIME/input codec thật.

Lượt đầu từ chối mirror vì allowlist đúng CDN; chẩn đoán thấy redirect chính thức sang ffmuc.media.ccc.de. Sau sửa, Android ghi302 CDN →200 mirror, tải thành công. Không mở allow-all redirect. Unit test từ chối suffix spoofing, đổi path, HTTP và private/loopback/link-local/CGNAT/ULA.

Bảo vệ là allowlist + DNS check trước kết nối, không phải IP pinning chống mọi DNS-rebinding. Không chứng nhận SSRF audit đầy đủ. HLS/DASH/DRM/signed query/playlist và nguồn chưa duyệt bị loại; không tăng phạm vi khi gặp403.
