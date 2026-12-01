# Rà soát hiệu năng
## Thay đổi có cơ sở
- RAM artwork cache LruCache8MiB, TTL ảnh60s/negative5s, tối đa4MiB tải từ mạng, decode thumbnail có cạnh lớn nhất khoảng640px bằng power-of-two sampling.
- Token mỗi lần bind so sánh identity tránh callback cũ ghi sai artwork, kể cả URL giống nhau. onRecycle hủy token; onTrimMemory xóa cache.
- TrackAdapter payload chỉ cập nhật current/Favorite, không bind artwork theo progress. Ui.text bỏ setText lặp; Player icon đổi theo state.
- Gộp Library refresh đang chạy; pending manual/media refresh vẫn được chạy lại. Resume dùng TTL8s, không thay kiểm tra quyền/readability của recommendation.
- Preview RecyclerView trong Home/Personalization không giành scroll với parent; không query DB trong onBind.

## Kết luận
Không chứng minh startup nhanh hơn: single cold2437→2535ms. PSS+444KB trong hai mẫu (~0.46%) không chứng minh rò rỉ hoặc ổn định dài hạn. Mẫu jank thay đổi có lợi nhưng quá nhỏ và chạy software GPU. Xem số liệu thô trong PERFORMANCE_MEASUREMENTS.md.

Không chạy stress/benchmark dài, không dựng thư viện nhạc hàng nghìn bài, không kiểm chứng mạng chậm/ảnh lỗi mọi dạng hoặc leak profiler. Không bỏ cập nhật trạng thái quan trọng để giảm số đo. Không sửa RecommendationEngine, ListeningTracker, AudioPlaybackService, NativePlayback, TransferService hay AudioConverter.
