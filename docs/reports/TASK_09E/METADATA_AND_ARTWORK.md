# Metadata, ảnh bìa và tên file

- Giữ title/artist/album nhúng nếu đọc được; field thiếu không ghi đè metadata hiện có bằng null.
- Descriptor có album hint tùy chọn khi extractor cung cấp; không tự đoán album hoặc nghệ sĩ từ tên video. Khi không có tag artist, dùng creator/uploader mà resolver trả.
- MP3 đã hợp lệ đi nhánh giữ nguyên byte. Metadata sẵn có và APIC trong MP3 gốc được giữ; hints có thể nằm trong Room/MediaStore mà không sửa file gốc.
- Khi cần chuyển đổi, giữ tag TIT2/TPE1/TALB và ảnh JPEG/PNG nhúng không quá2MiB trong ID3v2.3/APIC. MediaCodec/LAME192 vẫn là encoder hiện có.
- Không tự tải thumbnail web khi chưa có thông tin cho phép sử dụng ảnh; giấy phép audio không được tự gán cho ảnh. File YouTube thực tế có thể dùng artwork placeholder nếu audio không có ảnh nhúng.
- Tên file chuẩn hóa NFC, thay ký tự cấm/control, loại tên dot-only/reserved, giới hạn stem180 byte UTF-8 theo code point và thêm hậu tố job ID; không cắt nửa emoji.
- MediaStore lưu title/artist/album, MIME audio/mpeg, Music/NgheNhac, chỉ publish sau validation.

## Phép thử metadata
Dữ liệu test ngắn được tạo trên Android, có text tags và ảnh PNG do test tạo. Android MediaMetadataRetriever xác nhận input trước test, rồi xác nhận tag/ảnh sau conversion. Lượt giữ MP3 gốc so toàn bộ byte input/output bằng nhau.

Hai input URI khác nhau chứa cùng byte được đưa qua repository thực với Room test riêng: hai references dùng cùng output URI, library trả một item; xóa file có xác nhận gỡ cả references, giữ nguyên hai input gốc.

Đây là regression metadata/dedup có kiểm soát, không phải nguồn tải thay thế và không được tính là PASS SoundCloud hoặc phép tải YouTube mới. Các output fixture đã được xóa có chọn lọc; nhạc người dùng và hai output YouTube mới được giữ.
