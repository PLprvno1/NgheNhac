# TASK 21A – Changelog

## File mới

| File | Nội dung |
|---|---|
| `ui/home/DailyDiscovery.java` | Logic thuần (test được trên JVM): xoay chủ đề theo ngày, chủ đề dự phòng, trộn xen kẽ và lọc (set, link sai, trùng `TrackKey`), luật cache 24 giờ, giới hạn "Làm mới" và backoff |
| `ui/home/DiscoveryViewModel.java` | Tải bất đồng bộ (worker và `CancellationSignal`), cache trong prefs `home_discovery` dùng chung, dùng cache cũ khi lỗi, oEmbed từng cặp, prewarm resolver |
| `res/values/strings_home_discovery.xml` | 7 chuỗi tiếng Việt cho mục "Khám phá hôm nay" |
| `test/.../ui/home/DailyDiscoveryTest.java` | 5 unit test |

## File sửa (chỉ thêm vào, giữ nguyên thay đổi chưa commit của người dùng)

| File | Thay đổi |
|---|---|
| `res/layout/fragment_home.xml` | Thêm `discovery_panel` ngay sau "Dành riêng cho bạn" |
| `ui/home/HomeFragment.java` | Nối panel với `TrackAdapter`, `NativeTrackMenu` và `playMixed` (chọn bài, Phát tất cả, Phát ngẫu nhiên). Ẩn panel khi lọc Offline. Gọi `start()` khi `onResume` |
| `playback/nativeaudio/AudioPlaybackService.java` | Sửa NPE trong `historyTrack` (một dòng: `Long.valueOf`) |

## Không thay đổi

Không thêm API, dependency, Room schema, player hay service. Không sửa resolver (`SoundCloudStream`), Firebase hay kiến trúc tài khoản. Recommendation và các mục cũ trên Home giữ nguyên.
