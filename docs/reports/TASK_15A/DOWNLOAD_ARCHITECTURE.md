# Kiến trúc tải SoundCloud – TASK 15A

```mermaid
flowchart LR
  S[Search: nút Tải xuống] --> A[SoundCloudDownloadAction]
  SL[Saved Links: nút Tải xuống] --> A
  FP[Full Player: menu Tải xuống] --> A
  W[Widget player: OnlineDownloadAction] --> M
  A -->|1. SOUNDCLOUD:/YTDLP_SOUNDCLOUD: đã có| X[Đã tải trước đó → Offline / Đang tải → Download Manager]
  A -->|2| M[DownloadSourceResolver.soundCloudVerified]
  M -->|catalog đã xác minh| C[DownloadUi.confirm: nêu nguồn thật]
  A -->|3. Demo, không có ánh xạ| P[soundcloud_resolver.py: chỉ file gốc]
  P -->|401 / tắt tải| R[Dialog lý do cụ thể]
  A -->|4| R
  C --> T[TransferService → DownloadRepository]
  T --> D[AudioDownloadClient HTTPS] --> V[SHA-1 ghim + validate MP3]
  V --> AW[DownloadArtwork: ảnh bìa riêng] --> PUB[MediaStore Music/NgheNhac → COMPLETED]
  PUB --> OL[Offline Library / local-first]
```

## Tách capability tải và capability phát
- **Phát** (TASK 15): `SoundCloudStream`, `QueueMedia.isSoundCloudStream`, AAC HLS. TASK 15A **không** sửa phần này.
- **Tải** (TASK 15A): chỉ bật khi có ánh xạ đã xác minh trong `res/raw/download_sources.json`. Mỗi ánh xạ phải có `rights`, `licenseSource` và `sha1` 40 hex. Ánh xạ của nghệ sĩ còn có `provider=ARTIST_OFFICIAL` và `artwork`. Ở Demo còn thêm đường file gốc mà uploader bật tải, nhưng đường này hiện luôn bị chặn (cần đăng nhập).

## Danh tính và dữ liệu lưu
- Khóa task là `SOUNDCLOUD:<permalink>`. Permalink SoundCloud được giữ làm nguồn trong Room (`sourceKey`).
- Room `download_tasks.url` để **rỗng** cho nguồn catalog. Không lưu URL ký, token hay credentials; URL file của tác giả là URL công khai ổn định nằm trong catalog.
- `files/download-attribution/<id>.json` lưu: `canonicalPage` (permalink), `recordingSource` (trang giấy phép), `recordingSha1`, `provider`, `license`, `attribution` và `method`.
- Title, artist và duration lấy từ catalog và tag ID3, ghi vào Room như các bản tải khác.
- Artwork: MP3 của tác giả được giữ nguyên từng byte, nên ảnh bìa (chỉ từ `iN.sndcdn.com`, tối đa 2 MB, phải là JPEG/PNG) được lưu riêng ở `files/download-artwork/<taskId>`. Ảnh được tải **trước** khi công bố COMPLETED, bị xóa khi task lỗi, bị hủy hoặc bị xóa. Hiển thị qua `DownloadRepository.asLocal` → `MusicTrack.artwork = file:` → `Ui.readCover` (chỉ đọc đúng thư mục này). **Không đổi schema Room.**

## Tái sử dụng (không viết lại Download Manager)
- Toàn bộ cancel, retry, recovery, dedup theo nội dung, kiểm tra dung lượng, dọn staging và chỉ đánh dấu COMPLETED khi file hợp lệ đều là code sẵn có của TASK 07B/09/13.
- `verifyRecording` (SHA-1) đã có từ TASK 09A cho catalog. Nó ngăn công bố file nếu tác giả thay đổi file hoặc file bị hỏng.
- MP3 hợp lệ đi thẳng qua (`files.validate`). Định dạng khác vẫn dùng MP3 converter của TASK 15 (pipeline có song song).

## Local-first
`SoundCloudDiscoveryActivity.openPublicLink` kiểm tra lần lượt `SOUNDCLOUD:<link>` rồi `YTDLP_SOUNDCLOUD:<link>`. Nếu đã có file thì mở `OfflineMusicActivity`; nếu không thì mới stream native (TASK 15) hoặc mở Widget.

## Giao diện
- `OnlineCards`: thêm nút `online_download` (icon `ic_file_download` có sẵn) chỉ cho bài đơn. Dòng phụ thêm "Tải được từ nguồn có giấy phép" khi có ánh xạ.
- `LibraryFragment`: với Saved Link SoundCloud, nút giữa đổi thành "Tải xuống" (đóng dialog bằng Back hoặc chạm ra ngoài).
- `AudioPlayerActivity`: menu "Tải xuống" khi bài hiện tại là SoundCloud stream.
- `DownloadUi.confirm`: với khóa `SOUNDCLOUD:` có trang giấy phép, nêu đúng host gốc ("nguồn chính thức của nghệ sĩ" hoặc "kho nhạc có giấy phép") kèm câu "không phải máy chủ SoundCloud". Chạm vào thì mở trang giấy phép.
- `OnlineDownloadAction` (Widget, debug): ánh xạ đã xác minh được ưu tiên hơn resolver file gốc.
