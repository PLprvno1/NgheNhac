# Motion
| Tương tác | Thực hiện |
|---|---|
| Chuyển tab | Alpha180ms; không thêm nền fragment toàn màn gây overdraw |
| Favorite | Pulse0.9→1 trong180ms khi người dùng thao tác |
| Artwork | Crossfade170ms hiện có, cache hạn chế reset placeholder; không animate mỗi progress |
| Mini |180ms hiện có |
| Play/Pause |150ms hiện có |
| Dynamic palette |320ms hiện có |
| Wrapped |180ms hiện có |
| Chip/ripple/sheet/reorder | Component Material/RecyclerView đang dùng |

Ui.motionsEnabled kiểm tra ValueAnimator.areAnimatorsEnabled theo API; Favorite và artwork tôn trọng thiết lập. Smoke animation scale0 đạt; đã khôi phục global settings.

Không thêm bounce/blur/rotate/dependency, không loading animation vô hạn ngoài trạng thái tải thật. Download complete được biểu diễn bằng trạng thái/action thật; không thêm hiệu ứng ăn mừng. Không thêm swipe story vì nút Trước/Tiếp hiện có đủ dùng và ổn định. Không thêm toggle giảm motion giả trong Settings.
