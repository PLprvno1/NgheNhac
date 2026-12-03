# CHANGELOG – TASK 15A

Baseline: `32f55a3` cùng các thay đổi chưa commit của TASK 15 (xem `docs/reports/TASK_15/CHANGELOG.md`). Không commit, push hay release. Không thêm dependency.

## Dữ liệu
- `app/src/main/res/raw/download_sources.json`: thêm 6 ánh xạ `SOUNDCLOUD:https://soundcloud.com/scottbuckley/{hiraeth,sentinel,incredulity,convergence,starfire,unraveling}-cc-by` → MP3 chính thức tại `www.scottbuckley.com.au/library/wp-content/uploads/...`, kèm `rights=CC BY 4.0`, câu ghi nguồn đúng định dạng tác giả, `licenseSource`, `provider=ARTIST_OFFICIAL`, `artwork` (`i1.sndcdn.com`) và `sha1`.

## Java
- `data/download/DownloadSourceResolver`: đọc `provider` và `artwork`; thêm `provider(key)`, `artwork(key)` và `soundCloudVerified(permalink)` (chỉ ánh xạ có rights, trang giấy phép và SHA-1).
- `data/download/DownloadArtwork` (mới): lưu ảnh bìa riêng trong app (`fetch`, `uri`, `owns`, `read`, `delete`, `picture`), giới hạn 2 MB, chỉ JPEG/PNG, chỉ nhận host `iN.sndcdn.com`.
- `data/download/DownloadRepository`:
  - `saveAttribution` mở rộng cho `SOUNDCLOUD:` (lưu permalink, trang giấy phép, SHA-1, provider).
  - Ảnh bìa được tải trước khi công bố COMPLETED và bị xóa khi lỗi, hủy hoặc `delete`.
  - `asLocal` gắn artwork vào bài offline.
- `ui/download/SoundCloudDownloadAction` (mới): điểm vào dùng chung cho Search, Saved Links và Full Player. Xử lý: đã tải/đang tải → ánh xạ đã xác minh → file gốc (Demo) → lý do từ chối cụ thể. Có chống callback cũ (stale).
- `ui/download/DownloadUi`: hộp xác nhận nêu đúng nguồn file và mở trang giấy phép.
- `ui/download/OnlineDownloadAction`: ánh xạ đã xác minh được ưu tiên hơn resolver file gốc; reset `source` khi đổi bài.
- `ui/discovery/OnlineCards`, `res/layout/row_online_result.xml`: thêm nút `online_download` (`setDownloadAction`).
- `ui/search/SearchFragment`: nút Tải xuống cho bài đơn; thêm "Tải được từ nguồn có giấy phép" vào dòng phụ.
- `ui/library/LibraryFragment`: dialog Saved Link SoundCloud có nút "Tải xuống".
- `ui/player/AudioPlayerActivity`: menu "Tải xuống" khi đang stream SoundCloud.
- `playback/soundcloud/SoundCloudDiscoveryActivity`: local-first kiểm tra cả `SOUNDCLOUD:` và `YTDLP_SOUNDCLOUD:`.
- `ui/Ui.readCover`: đọc ảnh bìa đã lưu (chỉ trong `files/download-artwork`).
- `playback/soundcloud/SoundCloudNativeLauncher`: nút Hủy dùng chuỗi tiếng Việt của app.
- `data/download/AudioDownloadClient`: thêm `@SuppressLint("UsableSpace")` cho `downloadChunked` (lý do giống hàm gốc) để lint trở về baseline.

## Tài nguyên
- Mới: `res/values/strings_soundcloud_offline.xml`, toàn bộ chuỗi tiếng Việt cho các trạng thái tải.

## Test
- Mới: `app/src/test/.../ui/download/SoundCloudDownloadPolicyTest` (2 test) và `app/src/test/.../data/download/DownloadArtworkProbe`.
- Mới: `app/src/androidTest/.../data/download/Task15ASoundCloudDownloadTest` (9 test). Kiểm tra catalog luôn chạy; các ca live chỉ chạy khi có `-e liveScDownload true`. Bước `zzCleanupTask15ADownloads` dọn dẹp, trừ khi có `-e keepScDownloads true`.
