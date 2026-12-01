# Tích hợp download hiện có
Không thêm downloader/service/player. DownloadSourceResolver thêm map Source đã qua kiểm tra; TransferService cũ lấy Source theo key. DownloadRepository bổ sung chặn CCC chưa đăng ký và lưu attribution cho CCC, AudioDownloadClient kiểm DNS/redirect theo scope.

UI Developer Tool:
kiểm tra runtime → xác định nguồn (indeterminate) → descriptor đã kiểm tra → nút chủ động chuyển vào Download Manager. Không tự tải khi mở tool/player. File đã có hợp lệ được ưu tiên; kiểm cuối trả Đã có file hợp lệ mà không chạy extraction hoặc tạo job mới.

Sau handoff giữ:
QUEUED → CONNECTING → DOWNLOADING → VALIDATING_INPUT → CONVERTING nếu cần → VALIDATING_OUTPUT → SAVING → COMPLETED.
RESOLVING ở phiên resolver/UI, không thêm trạng thái/bảng Room bắt buộc. Bytes/total download thực, conversion progress timestamp như trước, hủy/retry/recovery vẫn engine cũ.

## Kết quả CCC
- HTTPS download thật42.175.542 byte, server audio/mpeg.
- MP3 qua validate header/MediaExtractor, không chuyển mã lại; copy nguyên byte theo nhánh MP3.
- Output audio/mpeg,2.635.920ms; Music/NgheNhac/Lightningtalks [job suffix].mp3, is_pending0.
- Room url rỗng cho nguồn mạng. Attribution trong files/download-attribution/jobUUID.json: sourceKey, title, creator, license, canonical page và license URL; không locator/header.
- Cache .part dọn sau kết thúc; MediaStore/scanner và Nhạc đã tải nhận file.
- Offline, launcher, notification và position tăng thực đã kiểm.
- Không tải bản thứ hai chỉ để đo hash; size output khớp Content-Length và nhánh copy được kiểm qua source/codec/output.

MP3 conversion với WAV/AAC/FLAC/Vorbis đã hồi quy bằng test JNI/Android hiện có. Không gọi Python để chuyển mã và không thêm FFmpeg. Chưa có live CCC non-MP3 trong scope whitelist; không suy ra PoC live mọi format.
