# TASK 18B – Changelog

## P0 – Khởi động và tài khoản

- `account/AccountSession.java`: constructor nhận `Supplier<String> signedInUid`. Supplier chỉ được gọi khi phiên đã lưu ở mode `firebase`. Guest và màn Login không còn khởi tạo `FirebaseAuth` (≈245 ms trên main thread).
- `app/MusicApplication.java`: truyền `FirebaseAccounts::signedInUid`.
- Không đổi: Room v3, DB riêng theo UID, dữ liệu chung, generation guard, Guest Import, hàng đợi theo tài khoản khôi phục ở trạng thái paused, cách ly dữ liệu.
- `openScope` và cache DB: đã đo (chuyển scope median 4 ms; 8 DB chiếm thêm ≈2,2 MB và 16 fd, có giới hạn). Giữ nguyên, không đóng DB đang dùng.
- Login và khôi phục queue paused không chạm Python (kiểm tra bằng log, không cần sửa).

## P0 – Phát nhạc SoundCloud

- `playback/soundcloud/SoundCloudStream.java`:
  - Gộp các resolve đồng thời cho cùng permalink (`inflight` theo trang, chỉ khi không `forceFresh`). Đường khôi phục 403 hoặc hết hạn (`forceFresh`) giữ nguyên.
  - Thêm `prewarm()`: chạy tối đa một lần cho tới khi thành công, trên worker có sẵn; chỉ ở profile có resolver nhúng (Demo).
- `ui/search/SearchViewModel.java`: sau khi có kết quả SoundCloud thì gọi `prewarm()`.
- `pythonresolver/.../soundcloud_stream.py`:
  - Request `{"warm": true}` chỉ khởi tạo extractor và lấy `client_id` public, cùng route và guard như một resolve. Không yêu cầu track nào, không trả URL nào.
  - Dùng lại một `ssl` context cho mọi request.
- Không đổi: PlaybackOwnership, local-first, MixedQueue, PlaybackSnapshot, buffer và cache, cơ chế truy cập stream. Vẫn chỉ có một ExoPlayer và một MediaSession.

## P1 – Thư viện

- `ui/library/LibraryText.java`: `normalize` bỏ regex `\p{M}`, có đường tắt ASCII và lọc dấu theo `Character.getType`. Kết quả giống hệt bản cũ (test so sánh hơn 6.000 chuỗi, kể cả Unicode đặc biệt). Thêm `memo()` dùng cho một lần sort hoặc group.
- `ui/library/LibraryGroups.java`: compile `\s+` một lần; comparator và sort nhóm dùng memo (n thay vì n·log n lần normalize).
- RecyclerView, DiffUtil, artwork, debounce và cache search: đã kiểm tra, frame khi cuộn ổn (xem benchmark). Không sửa. Giữ design system 18A.

## Test

- Mới: `androidTest/.../perf/Task18BPerformanceTest.java` (4 case), `androidTest/.../playback/soundcloud/Task18BStreamTest.java` (2 case).
- Cập nhật: `androidTest/.../account/Task19AAccountTest.java` (constructor mới; case Guest assert không gọi Firebase).

Mọi instrumentation tạm (`PERF18B-TMP`) đã được gỡ; `grep` không còn kết quả.
