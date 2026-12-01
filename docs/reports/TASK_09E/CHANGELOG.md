# Thay đổi TASK09E

## Hệ thống tải
- Cache một LiveData journal dùng chung; thống nhất lookup trạng thái và kiểm file trước Đã tải/mở offline.
- Player local-first đọc namespace direct cả khi Python tắt, không phụ thuộc IFrame/network để mở file đã có.
- Thêm DownloadSourceRefresh dùng worker/runtime cũ; retry qua canonical identity, không tái dùng locator hết hạn.
- RESOLVING, refresh nonce, late service rejection và deadline/queued timeout guards.
- HTTPS retry khôi phục từ registry/RAM/private stable-input sidecar.
- Manual retry không còn khóa vĩnh viễn sau3 lần; không auto retry.
- Publication lock và SHA256 dedup byte-identical output, gộp library theo URI; xóa file gỡ references completed tương ứng.
- Phân loại lỗi và progress byte/time đúng pha; giữ cleanup/input preservation hiện có.
- Bổ sung album hint, giữ metadata không-null, APIC nhúng khi chuyển đổi và tên file UTF-8 an toàn.

## Build và UI
- Demo mặc định bật Python/resolvers; dự phòng một property demoDownloads=false.
- Tách app/build-demo và app/build-standard, thêm ignore/wrapper tools/build-debug.ps1.
- Cấu hình interpreter build cục bộ trong local.properties, không đổi YouTube/Tavily key.
- Nhãn/lý do lỗi tiếng Việt; confirmation dùng nhãn nguồn thay raw technical URL.
- Không thay UI XML xanh đen, Room schema hoặc C++ LAME/Media3 engine. Thay đổi encoder Java chỉ ở metadata/ảnh nhúng, không viết encoder mới.

## Kiểm chứng
Thêm unit tên file/error classification và instrumentation cho recovery, fault rollback, metadata/dedup, lazy runtime, deadline, fresh YouTube flow, local-first, fallback và final bridge. Lưu cả lượt lỗi cleanup fixture, legacy D8 và profile mismatch; các lượt tương ứng đã sửa/kiểm lại, không tính thất bại thành PASS.
