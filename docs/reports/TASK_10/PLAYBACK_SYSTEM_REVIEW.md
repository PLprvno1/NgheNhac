# Audit hệ thống playback

Đã đọc inventory docs và báo cáo TASK04–09E; ưu tiên architecture/queue04, capabilities/playlist/speed05C, library/events06, audio tools07, personalization08, UI09 và cấu hình09E. Source là căn cứ khi báo cáo cũ khác phiên bản: Room hiện3, không phải1/2 trong báo cáo04/07.

| Vấn đề | Nguyên nhân | Xử lý TASK10 |
|---|---|---|
| Play Now chọn entry cuối khi object trùng | Loop ghi initialIndex mỗi lần track==selected | Chỉ nhận lần identity match đầu; fallback TrackKey vẫn giữ |
| Reorder với anchor đã mất | target=-1 không bị loại trước phép so currentIndex | Reject from/target<0 |
| State native khi online active | publish đọc trực tiếp player dù embedded owner | Mask playing/controls, Mini ẩn; queue vẫn giữ |
| Callback online cũ | Title YouTube không có document/session version | Token từng document và kiểm video identity; owner generation ở bridge |
| Không có observable source/online capability rõ | Chỉ cờ owner, state online nằm Activity | Thêm readonly OnlinePlaybackState và source gate |
| Chọn local khi online active bị từ chối chung | withController chặn mọi lệnh | Play Now/collection chủ động chuyển ownership trước khi play |
| Snapshot chứa artwork không an toàn hoặc entry hỏng | Serialize metadata nguyên trạng; parse runtime chưa bao phủ | Loại query/credential artwork, cap entry, skip malformed, normalize shuffle IDs |
| Restore callback sau service destroy | Background read post main có thể đến sau lifecycle | Guard destroyed trong restore/event batch |
| Online entry chưa ưu tiên file trực tiếp | UI mở online ngay, local-first chủ yếu ở download button | Lookup file hợp lệ ở Ui/openPublicLink trước online, token chống late open |
| Controller disconnected để state playing cũ | Release controller không đổi state | Công bố disconnected paused/controls disabled, xử lý future cancellation |

Listener/observer: Activity dùng LiveData lifecycle; NativePlayback refs một controller, releaseFuture khi clients0, tick1s chỉ khi local playing/UI clients. PlayerBackground đã có identity guard nên không refactor cache artwork. QueueState chỉ rebuild trên timeline/transition/shuffle/repeat. Online WebView cũ bị unmount/release, SoundCloud callback có instance check; giữ nguyên, bổ sung source check.

ListeningTracker thuộc service, không theo số màn hình. Unit mới xác nhận các lần observe lặp/pause/buffer không tạo event khác hoặc cộng thời gian pause. Không sửa thống kê đã lưu để làm đẹp số liệu.

Không thấy lý do thay schema3, audio focus hoặc native engine; giữ nguyên. Không tuyên bố audit memory leak bằng profiler: kiểm lifecycle/source và smoke, không heap-dump/leak detector toàn diện.
