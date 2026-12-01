# Thay đổi TASK 09B
- Thêm YouTubeDownloadRequest và3 unit test canonical identity/stale generation/invalid source.
- Thêm E2E instrumentation fresh download và reuse offline trong profile riêng.
- DownloadSourceResolver: exact mapping/quyền/checksum/license source.
- OnlineDownloadAction: capture/live identity check cho tải mới, local-first cho file cũ, chặn xác nhận lỗi thời.
- YouTubePlayerActivity: hook getVideoUrl chỉ đọc; giữ playback/unload hiện có.
- DownloadUi: canStart guard trước handoff.
- DownloadRepository: attribution canonical/CC0/license source/input checksum cho output YouTube.

Không đổi layout/resource giao diện, source catalog, encoder/native binaries, Python/yt-dlp, schema, native player, Home/Search hoặc SoundCloud. Tool Windows app.py giữ nguyên. Không sửa báo cáo TASK trước, không commit/push/release/ZIP.
