# Lưu và khôi phục phiên

Format vẫn version1, backward compatible: items(id,content URI,title,artist,album,artwork,duration), selected entry, position, shuffle, shuffled IDs, repeat,savedAtMs. Không lưu online signed locator/token. TASK10 không ghi online session thành hidden/background player.

Write/read qua snapshotWorker tuần tự; capture nhẹ trên player thread. Debounce180ms, playing checkpoint5s. Read kiểm content URI bằng worker, clamp position theo duration; missing current về first readable entry/position0; restore luôn pause/1x như trước.

Bổ sung safe artwork (content hoặc image host cho phép, không query/userinfo), cap5000entry khi đọc, bỏ entry parse runtime lỗi, normalize shuffled IDs trùng/unknown. Corrupt JSON/future version trả empty an toàn và log ngắn. Giới hạn5000 là phòng snapshot bất thường, chưa benchmark queue5000.

Service destroy invalidates async restore/event batches. Trong lifecycle hiện có, worker đơn giữ thứ tự write; không thêm database/session serializer thứ hai hoặc liên tục ghi snapshot từ UI tick.

TASK10 thực hiện hai phase instrumentation với force-stop ở giữa: prepare paused position12345ms/3entry, external process stop, verify process mới. UUID/current/order/Shuffle/Repeat khớp, positionError0ms trong ca đo, controllerReady1565ms một mẫu. Không suy thành performance benchmark hoặc kiểm reboot.

Isolated preferences test kiểm corrupt/future/missing/duplicate entries và sensitive artwork; không đổi snapshot người dùng cho ca lỗi.

Các ca live thay queue có chủ đích. Cuối bàn giao khôi phục nguyên file snapshot baseline của người dùng khi app đã stopped; không reset app/Room, queue test không thay vĩnh viễn phiên nghe cũ. Snapshot baseline hash được đối chiếu trong preservation audit. Khởi động mới vẫn paused. Reboot thiết bị/low-memory kill riêng chưa kiểm trong TASK10.

Sau khi mở Main để bàn giao, service ghi lại snapshot nên checksum thay đổi so với bản baseline đã khôi phục khi app dừng. Bước khôi phục trước khi mở app đã được kiểm tra khớp từng byte. Telemetry xác nhận khôi phục đủ 26 mục, skipped=0; MediaSession ở trạng thái Pause. Xem logs/final-device-state.json. Không khẳng định snapshot giữ nguyên từng byte sau khi service ghi lại.
