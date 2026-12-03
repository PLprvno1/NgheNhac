# Kết quả thực nghiệm tải – TASK 15A

Phân loại:
- **live:** mạng thật.
- **controlled:** lỗi được tạo có chủ đích.
- **emulator:** AVD Pixel_4 (Android 17, x86_64), không có thiết bị thật.

Mọi bằng chứng là bản tải **mới trong TASK 15A**, không dùng file tải từ các task trước.

## PoC trên host (live)
`logs/host-official-mp3-check.json`. Tải trọn file MP3 chính thức bằng User-Agent của app:

| File | HTTP | Kích thước | Frame | Duration | Bitrate | ID3 |
|---|---|---|---|---|---|---|
| sb_hiraeth.mp3 | 200 audio/mpeg | 13.851.302 | 13.255 | 346,25 s | 320 | có |
| Sentinel.mp3 | 200 | 8.132.670 | 7.782 | 203,28 s | 320 | có |
| sb_phoenix.mp3 | 200 | 16.524.168 | 15.813 | 413,07 s | 320 | có (bị loại khi ghép, xem nghiên cứu) |
| Aphelion.mp3 | 200 | 16.894.139 | 16.167 | 422,32 s | 320 | có (bị loại) |
| Incredulity.mp3 | 200 | 14.969.441 | 14.325 | 374,20 s | 320 | có |

ID3 của tác giả chỉ có text (~1,1 KB), **không nhúng artwork**. App bổ sung artwork bằng cách lưu riêng, không sửa file MP3 (xem kiến trúc).

## Trên Pixel_4 (live, emulator), APK Demo cuối `06438ba1…`
`Task15ASoundCloudDownloadTest`, `logs/logcat-task15a-demo-final.txt`, `logs/instrument-task15a-demo-final.txt`:

| Ca | Kết quả |
|---|---|
| Hiraeth → Download → MediaStore → Offline Library | **PASS**. COMPLETED sau 18,6 s, 13.851.302 byte, **SHA-1 trùng file tác giả**, `audio/mpeg` 44,1 kHz stereo, duration 346.227 ms (SoundCloud 346.244 ms), tag `Hiraeth / Scott Buckley`, artwork `file:` có sẵn ngay khi COMPLETED, `url` trong Room rỗng, file ghi nguồn có `provider: ARTIST_OFFICIAL`, không còn file `.part`. |
| Bấm tải lần hai (dedup) | **PASS**. Cùng task id, cùng file, không thêm bản ghi. |
| Cancel khi đang tải, rồi retry | **PASS**. CANCELLED, file `.part` bị xóa, `localUri=null`. Retry → COMPLETED, SHA-1 đúng. |
| Mất mạng giữa chừng (`svc wifi/data disable`), rồi retry | **PASS**. FAILED `network`, file tạm bị xóa. Retry sau khi có mạng → COMPLETED (attempts=2). |
| Sai SHA-1 (controlled, key riêng) | **PASS**. FAILED `recording`, không công bố file, đã dọn. |
| Vừa stream SoundCloud (TASK 15) vừa tải bài khác | **PASS**. Stream vẫn phát (vị trí 9 → 15.181 ms) trong lúc Starfire tải xong. |
| File đã tải bị xóa ngoài app (controlled) | **PASS**. `resolve` không còn trả bài offline; task FAILED `missing`, có thể retry. |
| Dọn dẹp | **PASS**. Xóa toàn bộ 6 khóa fixture, gồm file MediaStore, artwork và file ghi nguồn. |

Lượt 1 (`logs/instrument-task15a-live-1.txt`) có **1 FAIL thật**: `cover saved: null`. Nguyên nhân: artwork được tải *sau* khi task đã báo COMPLETED (race). Đã sửa để tải artwork trước khi công bố COMPLETED, và xóa artwork khi task thất bại hoặc bị hủy. Lượt 2 và lượt cuối đạt 9/9.

## Kiểm thử UI bằng adb (live, emulator)

| Ca | Kết quả | Bằng chứng |
|---|---|---|
| Search SoundCloud: có nút Tải xuống cho bài đơn | PASS | `screenshots/01` |
| Đang kiểm tra nguồn tải | PASS | `screenshots/02` |
| Bài không có nguồn xác minh (Effervescence): "Nguồn không cấp quyền tải · Người đăng chưa bật tải file gốc cho bài này." | PASS | `screenshots/03`, logcat `SC_DOWNLOAD_REFUSED code=UPLOADER_DOWNLOAD_DISABLED` |
| Thẻ có nguồn xác minh hiện "Tải được từ nguồn có giấy phép" | PASS | `screenshots/04` |
| Hộp xác nhận nêu đúng nguồn "scottbuckley.com.au · nguồn chính thức của nghệ sĩ, không phải máy chủ SoundCloud", "MP3 gốc · Giữ nguyên chất lượng" | PASS | `screenshots/05` |
| Tải Sentinel từ UI, bấm lại → "Đã tải trước đó" → Mở bài đã tải → phát bản local (artwork đã lưu, 03:23) | PASS | `screenshots/07`, `08-opened-downloaded-track.png` |
| Tắt Wi-Fi và dữ liệu (`Active default network: none`), về Home, tắt màn hình: vị trí 50,9 → 81,5 → 109,9 → 143,2 s, trạng thái `Asleep` | PASS | `logs/offline-screen-off-sentinel.jsonl` |
| Local-first khi offline: mở link SoundCloud Hiraeth → phát file đã tải, 0 lần resolve stream | PASS | `screenshots/09` |
| Full Player khi đang stream Convergence: menu "Tải xuống" → hộp xác nhận nguồn nghệ sĩ | PASS | `screenshots/10`, `11` |
| Bản reupload trùng tên không được ghép nguồn | PASS | `screenshots/12` |
| Saved Link SoundCloud (fixture "TASK15A Sentinel"): nút "Tải xuống" → "Đã tải trước đó"; fixture đã bỏ lưu | PASS | `screenshots/13`, `14` |
