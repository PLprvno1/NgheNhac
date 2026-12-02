# E2E test results
01/12/2026. Kiểm thử trên emulator-5554; dữ liệu audio local thật đang có trong thư viện.

## Local E2E
Task12AFlowTest.localSearchFavoritePlaylistReopenAndPlayback:
1. Chọn một track hiện hữu chưa được yêu thích.
2. Qua UI chọn Search/Thiết bị, nhập title và Search.
3. Favorite và bấm hàng kết quả; kiểm tra favoriteNow trong Room và playback.playing.
4. Favorites → menu bài → thêm playlist → tạo tên UUID riêng → đổi tên.
5. Mở dialog Add, chọn hai hàng, Save; kiểm tra số entries, menu Move down và thứ tự entryId.
6. Play all, Back, Library query tên playlist, mở lại và Play all; so TrackKey đang phát với entry đầu.
7. Remove entry, Delete playlist qua xác nhận, Remove favorite; kiểm tra DB sau từng bước.
8. finally dọn playlist riêng/favorite mới và pause native.

Đã đạt ở các lượt functional/standard được ghi trong log. Lỗi định vị hidden view, ambiguous text và row chưa render trong các lượt đầu là lỗi harness, không báo là bug production; sửa matcher visible/id và tìm playlist bằng query UI.

## Online
YouTube UI search mới có kết quả và mở YOUTUBE; SoundCloud UI search mới trả 11 kết quả và mở SOUNDCLOUD. Lượt đầu đọc nhầm RecyclerView từ fragment ẩn; đã scope việc đo vào primary navigation fragment, không dùng count cũ làm nghiệm thu.

## Recovery
- Lifecycle: latch block single libraryWorker, stop/start screen, generation guard invalidated, release worker.
- Missing file: dùng URI không tồn tại trong playlist tạm, Play all không được thay queue/khởi phát; fixture row được xóa sau test.
- Empty: query UUID không có kết quả, text trạng thái hiện; Favorite Mix rỗng có Play/Save disabled.

Các kết quả cuối theo TEST_RESULTS và logs; không dùng file cũ để nghiệm thu tải mới.

Lưu ý dữ liệu local: thư viện ban đầu có cả file demo của các task trước (ví dụ TASK04B-Local-Tone, 05B A/B). Luồng E2E dùng file hiện có theo phạm vi TASK12A; đây không phải phép nghiệm thu tải mới hay tìm bài online tương ứng. Dữ liệu demo cũ được giữ vì thuộc baseline Room; fixture playlist/track tạo riêng trong TASK12A đã dọn về 0.
