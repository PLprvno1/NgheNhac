# CHANGELOG – TASK 15 FINAL

Không đổi schema Room (v3), không thêm dependency, không sửa resolver stream/download.

## Production
- `playback/nativeaudio/AudioPlaybackService`:
  - Thêm `historyTrack()` (LOCAL hoặc SoundCloud identity; bỏ qua metadata dự phòng).
  - Tracker lắng nghe thêm `EVENT_MEDIA_METADATA_CHANGED`.
  - Prefetch metadata (`prefetchUpcomingMetadata`, tối đa 2 bài, chỉ khi `playWhenReady`).
- `data/repository/MusicRepository`: `beginListening` → `TrackRows.stored`; `recent()` → `TrackRows.restored`; thêm `soundCloudTracks()`.
- `data/database/LibraryDao`:
  - `statsRows` nhận `SOUNDCLOUD:`.
  - Thêm `soundCloudTracks()` và `removeUnusedSoundCloudTracks()`.
  - `removeHistory` và `clearHistory` dọn metadata SoundCloud mồ côi.
- `ui/personal/RecommendationEngine`: thêm `supported()`; thay ba điều kiện chỉ nhận `LOCAL:`.
- `ui/personal/PersonalizationModel`: `Data.candidates`; ứng viên SoundCloud lấy từ Room.
- `ui/personal/PersonalizationActivity`: phát qua `playMixed`; nhãn nguồn SoundCloud.
- `ui/personal/WrappedActivity`: playlist Wrapped dùng `candidates` và `playMixed`.
- `ui/stats/ListeningStatistics`: dùng `RecommendationEngine.supported`.
- `ui/library/ListeningHistoryActivity`: `TrackRows.restored`, nhãn "SoundCloud", phát qua `playMixed`.
- `ui/home/HomeFragment`: Nghe gần đây phát qua `playMixed`.
- `res/values/strings_polish_copy.xml`, `strings_audio_tools.xml`: nhãn phạm vi "Nhạc thiết bị và SoundCloud".

## Test
- Mới: `app/src/test/.../playback/nativeaudio/Task15FinalHistoryTest` (3 test JVM): event chỉ bắt đầu sau metadata thật; pause không tính; thống kê và đề xuất nhận SoundCloud nhưng không nhận YouTube; bản reupload không được tính chung.
- Mới: `app/src/androidTest/.../ui/library/Task15FinalTest` (3 test): history live, `MixedQueue` theo profile, dọn metadata mồ côi. Test tự dọn dữ liệu qua `removeHistory`.
