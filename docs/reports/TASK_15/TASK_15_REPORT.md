# TASK 15 – SoundCloud Native Streaming & Background Playback

**Ngày:** 02/12/2026
**Baseline:** `32f55a3`; working tree có sẵn thay đổi `.idea/misc.xml` và Chaquopy 3.12 của người dùng. Không commit, push hay release.
**Trạng thái:** **PASS có điều kiện / được người dùng tạm chấp nhận.** Bài SoundCloud public phát toàn bộ qua Media3 native và tiếp tục phát khi tắt màn hình. Một số ca Phase D còn NOT_TESTED hoặc PARTIAL (xem TEST_RESULTS).

## Kết quả chính
- Đường phát: SoundCloud Search, link chia sẻ hoặc Saved link → local-first → `SoundCloudNativeLauncher` → `NativePlayback.playNativeItems` → `AudioPlaybackService` (một ExoPlayer, một MediaSession) → `ResolvingDataSource` → AAC HLS 160k.
- Không tải hoặc chuyển MP3. Không có player thứ hai.
- Bằng chứng:
  - Hiraeth 05:46 phát toàn bộ, position tăng khi màn hình Asleep.
  - Queue 8 bài từ live Search phát liên tục 12 phút 43 giây với màn hình tắt, tự chuyển bài hai lần.
  - Bảy test live đạt: seek, Next, bỏ qua preview, phục hồi 403, chống stale, hủy preflight, snapshot không lưu URL ký.
- Track SNIP (nghe thử) và BLOCK bị nhận diện và không bao giờ phát giả.
- Không lưu URL ký, token hay client id vào Room hoặc snapshot.
- Release và Standard không đổi (Widget foreground).

## Phương án
Phương án C (yt-dlp có sẵn trong Demo, client id công khai của web SoundCloud, chỉ dùng `hls_aac`) là **phương án duy nhất chạy được với ngân sách 0 và không cần credentials**. Official API (A) trả 429 khi không có token và cần Artist Pro cùng backend giữ secret (E). Chi tiết ở SOUNDCLOUD_RESEARCH, GITHUB_PROJECT_COMPARISON và STREAM_EXPERIMENT_RESULTS.

**Lưu ý quyền truy cập:** phương án C dựa trên API nội bộ, không phải credentials cấp cho NgheNhac. Tính năng chỉ bật trong Demo debug cho mục đích học tập và tắt được bằng `-PsoundcloudNativeStream=false`. Xem USER_ACTION_REQUIRED.

## Thay đổi
Xem [CHANGELOG](CHANGELOG.md). Dependency mới duy nhất: `media3-exoplayer-hls:1.11.1`. Kiến trúc: [BACKGROUND_PLAYBACK_ARCHITECTURE](BACKGROUND_PLAYBACK_ARCHITECTURE.md). Capability: [SOURCE_CAPABILITY_MATRIX](SOURCE_CAPABILITY_MATRIX.md).

## Build, test, lint
Demo và Standard đều build thành công, unit test 73/73, lint 0 lỗi và 11 cảnh báo. Instrumentation hồi quy đầy đủ cho hai profile và đối chiếu Room sau kiểm thử **chưa chạy**, vì người dùng dừng để chuyển sang ưu tiên khác. Demo hiện đang cài trên Pixel_4 (cài lại lúc 18:37:39, cùng bản build 18:18).

## Còn tồn tại
[KNOWN_LIMITATIONS](KNOWN_LIMITATIONS.md):
- Phụ thuộc api-v2.
- Lần resolve đầu mất khoảng 9 s.
- Chưa ghi lịch sử nghe cho bài SoundCloud.
- Chưa có link "Mở trên SoundCloud".
- NOT_TESTED: hết hạn tự nhiên, mạng, media button, Bluetooth.
