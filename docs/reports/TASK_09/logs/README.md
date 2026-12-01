# Đọc log
Log từ lần chạy thực, lọc URL/credential; UTF-16 PowerShell chuyển sang UTF-8.
Các file initial/recheck giữ cả timeout harness:
- Recent/Downloads không chứa file adb-push; chọn Internal storage/Download thành công.
- Copy live DB/WAL từng không nhất quán; copy khi app dừng có integrity ok. Tên output theo metadata.
- Offline initial đợi row khi target đã auto-open Player; offline-verified xác nhận playback offline tại launcher.
- Snapshot phải đợi debounce180ms; Queue resource là queue_item_title.
- SoundCloud đổi title theo metadata; ảnh Back giữ query/17results, recheck xác nhận playback/Pause.
- Responsive từng chạm Play trước dump hoặc swipe trên Mini; landscape-motion là lần kiểm lại đã đạt.
- Queue cleanup gặp nav ẩn do keyboard; reorder/playlist đã đạt; lần khởi động sau trả Home.
Không biến timeout thành PASS; ca chưa thử vẫn ghi NOT_TESTED.
