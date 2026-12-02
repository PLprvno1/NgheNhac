# Product roadmap đề xuất

## TASK 12 — Hoàn tất luồng người dùng hiện có (P0)
Mục tiêu: audit thao tác thực trên Home/Search/Library/Playlist/Favorite/Offline và sửa dead-end, loading/error/empty, accessibility copy. Phạm vi: không thêm nguồn/API. Dependency: baseline TASK10. Rủi ro: navigation/state regression. Nghiệm thu: test case mỗi action, emulator screenshot/log thật, Room trước/sau bảo toàn.

## TASK 13 — Download/offline integrity & capability UX (P0)
Mục tiêu: trạng thái nhất quán giữa resolver, Download Manager, MediaStore và Room. Phạm vi chỉ nguồn tải được phép/đã kiểm chứng; hiển thị unsupported/failure chính xác. Dependency TASK12. Rủi ro cao do file và Room. Nghiệm thu: duplicate/cancel/retry/file-deleted/offline playback; không báo downloaded nếu URI không tồn tại; không xóa dữ liệu cũ.

## TASK 14 — Search/cache/metadata (P1)
Mục tiêu: debounce, cache TTL, pagination, dedup và metadata/artwork provenance. Dùng YouTube API, SoundCloud oEmbed/Widget và Tavily hiện có. Dependency quota accounting/UX TASK12. Rủi ro stale result, quota. Nghiệm thu: kiểm thử cache hit/expiry/cancel/429/quota, không lưu signed URLs/keys.

## TASK 15 — Library & playlist continuity (P1)
Bulk add/remove, play next, local-first and unavailable-file repair. Reuse Room/Media3. Rủi ro migration/queue. Chỉ tiến hành nếu TASK12 cho thấy friction.

## TASK 16 — Personalization clarity (P2)
Explainable local recommendations/Smart Mix/Wrapped; dùng events hiện có; không gọi AI, không thêm paid API. Nghiệm thu cold-start, insufficient-history, privacy/clear history.

## TASK 17 — Android integration (conditional)
MediaLibraryService/Auto/cast/headset refinements nếu có nhu cầu demo cụ thể; cần thiết bị kiểm thử. Trì hoãn tới khi user value và hardware acceptance sẵn sàng.

Automatic Lyrics vẫn deferred tới khi có nguồn được phép và coverage ổng định.
