# Retry và phục hồi

## Locator và input bền vững
YouTube/SoundCloud lưu stable source identity, không lưu signed locator hoặc headers/token vào Room. Mỗi retry trực tiếp resolve lại từ ID/permalink dù RAM còn địa chỉ cũ. Sau process death không cố dùng locator đã hết hạn.

HTTPS file thông thường có validator riêng: không query/signed URL/credentials/platform URL. Canonical file input được giữ trong private attribution sidecar; retry thử source registry, RAM rồi sidecar đã kiểm lại identity. task.url network vẫn rỗng. FILE/SAF giữ content URI và permission theo cơ chế cũ.

## State và hủy
RESOLVING là giá trị trạng thái mới, không phải cột/schema mới. Retry dùng cùng job ID, tăng attempts khi thực sự queue hoặc resolve thất bại. Retry thủ công không bị khóa vĩnh viễn sau3 lần; không có vòng tự lặp vô hạn.

Mỗi lượt refresh có nonce. Hủy loại ticket và đánh dấu CANCELLED; service submission cũ đến muộn không được queue lại. Generation/lifecycle của Player loại kết quả của bài trước. Deadline40s chỉ cho một callback; request đã timeout lúc còn trong queue không bắt đầu transport. CPython đang chạy không bị cưỡng bức kill.

## Lỗi và dọn dẹp
- Offline, SocketTimeout, ENOSPC, size cap, decode/format/encoder, source/auth/disabled, missing và interrupted có trạng thái/lời nhắn riêng.
- Kiểm ENOSPC bằng fault injection qua chính pipeline; không làm đầy ổ đĩa.
- Mọi đường lỗi/hủy dọn .part và .encoded.part; input local gốc được giữ.
- Khi khởi động, job đang dở được phục hồi nếu publication đã hợp lệ; nếu chưa thì FAILED/interrupted và dọn staging thuộc cache download.
- Output mất hoặc sai size/pending thì bỏ trạng thái Đã tải, đánh dấu missing; không tự xóa dữ liệu Room khác.
- Giới hạn200MiB và connect/read timeout15s giữ nguyên; MediaCodec có stall timeout.
- Tiến độ conversion dùng thời gian media; trước validation/saving đổi lại thành byte thực để không hiển thị microsecond như dung lượng.

## Kiểm chứng
Hai video mới: cancel lần1 → cài locator hết hạn có kiểm soát vào RAM → retry hai lần liên tiếp → chỉ một refresh hợp lệ → MP3 mới cùng journal, attempts2. Locator giả không được dùng cho transfer thật.

Các ca có kiểm soát kiểm tra service nonce đến trễ, missing output, interrupted resolver, orphan staging, timeout, ENOSPC, mất mạng, lỗi conversion, HTTPS sidecar sau mất RAM, giữ input và cleanup. Không dùng các ca này để báo SoundCloud/YouTube live thành công.

Không hỗ trợ HTTP Range/resume từ một phần file; retry tải lại từ đầu. Nếu app mất foreground trong lúc resolve, phiên có thể dừng/interrupted; người dùng quay lại để thử lại.
