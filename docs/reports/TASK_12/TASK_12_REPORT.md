# TASK 12 — User Flow Completion & UX Stability
Ngày thực hiện: 01/12/2026. Baseline kỹ thuật TASK10, định hướng TASK11.
## Kết quả: PARTIAL
Đã sửa lỗi và chạy kiểm thử mới. Chưa nghiệm thu toàn bộ từng nút/menu và E2E search online → playlist → tải mới → offline. Không dùng kết quả task cũ thay cho kết quả mới.
## Lỗi và giải pháp
1. OfflineMusicActivity hiển thị mini player từ queue native được giữ lại dù ownership đã sang online. Nguyên nhân: chỉ xét TrackKey, không xét nativeActive. Sửa để dùng cùng ownership gate với MainActivity; không xóa queue và không thay player. Bổ sung Task12OfflineOwnershipTest.
2. Reload offline đang chạy có thể trả về sau stop/start. Guard started có thể lại true ở lần start mới; generation cũ không bị hủy khi stop. Tăng generation khi stop để bỏ kết quả cũ. Đây là lỗi lifecycle xác định qua source; chưa có deterministic race instrumentation riêng.
## Kiểm chứng mới
Demo build/test/lint và Standard build/test/lint đã chạy; xem logs. Instrumentation Demo 7/7 và Standard 5/5. Bottom navigation Home/Search/Library/Favorites được bấm thực bằng adb UI automation, lưu hierarchy và 4 ảnh mới. Smoke audio tools/theme không đồng nghĩa đã kiểm tra mọi nút trong màn đó.
## Bảo toàn
Không đổi Room schema, API/dependency, player hay ownership architecture. Không reset dữ liệu. Các test audio focus/sleep có phát file thật trong thư viện và có thể thêm listening events/đổi phiên đang giữ. Không khẳng định snapshot người dùng được giữ byte-identical sau các lượt playback test.
## Backlog
TASK13: download/file reconciliation và recovery; TASK14: quota/cache/search; kiểm thử E2E đầy đủ và action-level còn thiếu phải hoàn tất trước khi coi product acceptance PASS.
Xem [matrix](FEATURE_COMPLETENESS_MATRIX.md), [kết quả](TEST_RESULTS.md), [giới hạn](KNOWN_LIMITATIONS.md).
