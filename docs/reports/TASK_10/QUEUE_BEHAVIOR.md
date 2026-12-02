# Queue TASK10

Giữ các quy tắc TASK04/05C: Play Now thay timeline từ collection, Play Next chèn sau current theo thứ tự hiệu lực, Add cuối, Remove theo UUID và bảo vệ current, reorder chỉ upcoming, Clear Upcoming giữ current/past. Shuffle dùng Media3 permutation; tắt về physical order. Repeat Off→All→One→Off, Next thủ công vẫn có thể chuyển khi RepeatOne.

TrackKey định danh nội dung; mediaId UUID định danh lần xuất hiện. Fix Play Now chọn lần identity match đầu khi cùng object lặp, không chọn entry cuối. Không dùng index UI cũ để remove/move: service tìm lại ID/anchor. Fix reject anchor/from không tồn tại.

Controlled native engine test với file thật:3entry (A,B,A), ID hai A khác; reorder giữ current/vị trí, enqueueNext/Add, ShuffleOn/Off, cycle Repeat, ClearUpcoming, Previous/Next, seek/speed. Queue Editor có screenshot order thực từ QueueState. Không xóa nhạc/Room khi edit queue.

Snapshot test kiểm duplicate TrackKey nhưng khác ID, order có duplicate/unknown được normalize. Snapshot phục hồi queue3entry sau force-stop khớp UUID/order/mode/position, paused.

Giới hạn nghiệm thu: chưa chạy thư viện/queue hàng nghìn mục hoặc hết toàn bộ lượt Repeat tự nhiên, empty queue/single item toàn bộ thao tác chưa được đo riêng trong TASK10. Các logic đó giữ source TASK04 và unit cũ, không dùng báo cáo cũ để gắn PASS mới.
