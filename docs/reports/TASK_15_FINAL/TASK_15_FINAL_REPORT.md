# TASK 15 FINAL – Unified Music Experience Completion

**Ngày:** 02/12/2026. **Baseline:** TASK 15B.3 (Git `32f55a3` cùng các thay đổi chưa commit của TASK 15 → 15B.3). Không commit, push hay release.
**Trạng thái:** **PASS** trong phạm vi kiểm thử giới hạn đã nêu. Gộp 15B.4 (History), 15B.6 (Recommendation & Wrapped) và 15B.7 (Regression & Stability).

## Chức năng mới
1. **Listening History cho SoundCloud native.**
   - `AudioPlaybackService.historyTrack()` ghi bài stream theo identity `SOUNDCLOUD:<permalink>` qua `ListeningTracker` hiện có. Tracker chỉ cộng thời gian khi `isPlaying`, nên pause, buffering và seek không được tính.
   - Khi item còn metadata dự phòng (slug permalink), không bắt đầu event; event bắt đầu sau khi resolver điền metadata thật (lắng nghe thêm `EVENT_MEDIA_METADATA_CHANGED`). Phiên giữ `mediaId` nên không bị đếm hai lần.
   - Bản tải và file local độc lập giữ khóa `LOCAL:` riêng; không ghép theo tên.
   - `MusicRepository.beginListening` dùng `TrackRows.stored` (mapper đa nguồn của 15B.2/15B.3).
   - Lịch sử nghe và Nghe gần đây hiển thị nhãn "SoundCloud", và phát lại qua `PersonalViewModel.playMixed` (local-first, giới hạn Standard).
2. **Recommendation, Smart Playlist, Wrapped.**
   - `RecommendationEngine.supported()` nhận `LOCAL:` và `SOUNDCLOUD:` (không nhận YouTube).
   - `PersonalizationModel.Data` có thêm `candidates`, gồm thư viện thiết bị cộng bài SoundCloud đã nghe, yêu thích hoặc có trong playlist (`LibraryDao.soundCloudTracks`). `library` vẫn chỉ gồm nhạc thiết bị.
   - `statsRows` và `ListeningStatistics` tính cả SoundCloud.
   - Smart Playlist và Wrapped phát qua `playMixed`.
   - Nhãn phạm vi đổi thành "Nhạc thiết bị và SoundCloud".
3. **Ổn định.**
   - Xóa một mục lịch sử hoặc xóa toàn bộ lịch sử thì dọn metadata SoundCloud mồ côi (`removeUnusedSoundCloudTrack(s)`); Favorites, Playlist và lịch sử còn tham chiếu thì giữ lại.
   - Prefetch metadata 2 bài kế tiếp chỉ chạy khi đang phát, nên restore snapshot không khởi động Python.

## Lỗi đã phát hiện và sửa trong task
- Wrapped, Thống kê và Smart Playlist ghi "Nhạc thiết bị" dù dữ liệu đã gồm SoundCloud. Đã sửa nhãn.
- Dòng SoundCloud trong Smart Playlist dùng nhãn nguồn local. Đã sửa thành "SoundCloud".

## Kiểm thử (tóm tắt, chi tiết trong [TEST_RESULTS](TEST_RESULTS.md))
- **Build:** Demo và Standard build đạt, unit test **88/88**, lint **0 lỗi / 11 cảnh báo** (bằng baseline).
- **Instrumentation:** Demo **10/10**; lặp lại 3/3 trên đúng APK bàn giao. Standard **4/4**.
- **E2E live:** Search SoundCloud → phát → tắt màn hình 45 s → Lịch sử → Daily Mix → phát lại (local-first) → Wrapped: **PASS**. Smoke nhạc local: **PASS**. Ca UI trên Standard (Lịch sử → Widget): **PASS**.

## Dữ liệu và bàn giao
- Room v3, `integrity_check=ok`. Sau khi dọn các lượt nghe do test tạo (8 event, xóa qua `removeHistory`), số dòng **trùng hoàn toàn baseline** (`logs/room-before.json` / `room-after.json`).
- Snapshot hàng đợi và prefs cá nhân hóa đã được khôi phục, trùng từng byte bản sao lưu.
- APK Demo `9e5221c7…` đã cài và mở được, SHA-256 khớp bản build (`logs/handoff.json`).

[CHANGELOG](CHANGELOG.md) · [Giới hạn](KNOWN_LIMITATIONS.md) · [Việc người dùng cần làm](USER_ACTION_REQUIRED.md)

Dừng tại TASK 15 FINAL.
