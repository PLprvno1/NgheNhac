# Nghiên cứu tải nhạc SoundCloud – TASK 15A

Baseline: `32f55a3` cùng toàn bộ thay đổi chưa commit của TASK 15 (native AAC HLS streaming, tải YouTube theo Range, tối ưu MP3 converter). Ngày thực hiện: 02/12/2026.

## Nguyên tắc
Quyền **phát** khác quyền **lưu offline**. TASK 15 phát được full-track AAC HLS, nhưng việc đó chỉ cho biết SoundCloud cho phép stream. Không có trường nào trong metadata hay manifest cấp quyền lưu file. Vì vậy TASK 15A **không** dùng các tín hiệu sau làm căn cứ tải: `public`, `policy=ALLOW/MONETIZE`, HTTP 200 của stream, hay việc giải mã được HLS.

## Các hướng đã rà soát

| Hướng | Kết quả | Căn cứ |
|---|---|---|
| A. File gốc trên SoundCloud do uploader bật tải, qua xác thực hợp lệ | **BLOCKED** | Lượt kiểm tra mới (`logs/host-soundcloud-original-download.jsonl`): Hiraeth và Sentinel có `downloadable=false` (`UPLOADER_DOWNLOAD_DISABLED`). The Following có `downloadable=true` nhưng endpoint file gốc yêu cầu đăng nhập (`ORIGINAL_REQUIRES_AUTH`, cùng nguyên nhân HTTP 401 của TASK 09D/09E). NgheNhac không có credentials SoundCloud; Official API cần Artist Pro (TASK 15). |
| B. Nguồn tải chính thức do nghệ sĩ cung cấp | **PASS, đã tích hợp** | Trang thư viện của Scott Buckley có nút **"MP3 (Full Mix)"** và ghi rõ "Creative Commons Attribution 4.0 International License … free for use in any project (including commercial) as long as I'm credited". Định dạng ghi nguồn tác giả yêu cầu: `'Hiraeth' by Scott Buckley - released under CC-BY 4.0. www.scottbuckley.com.au`. Máy chủ trả `200 audio/mpeg` cho User-Agent của app, URL ổn định, không có query hay chữ ký. |
| C. Lưu AAC/HLS của SoundCloud | **Không áp dụng** | Không tìm thấy cơ chế nào cấp quyền lưu offline cho stream. Điều khoản API SoundCloud cấm lưu file hoặc nghe offline. Giấy phép CC-BY của bản ghi không thay đổi cờ tải trên SoundCloud (đây cũng là quyết định của TASK 09D). |
| D. Kho nhạc có giấy phép độc lập (ánh xạ cũ) | Giữ nguyên | Mục `open-goldberg/kimiko-ishizaka-goldberg-12` → Free Music Archive (CC0) có từ TASK 09A, nay dùng chung luồng mới. |
| E. Remux M4A hoặc chuyển MP3 không cần FFmpeg | Có sẵn, không cần cho nguồn B | Pipeline TASK 07B/09E (MediaExtractor + MediaCodec + LAME) đã chuyển AAC/M4A sang MP3. Nguồn B đều là MP3 CBR 320 kbps, nên được giữ nguyên từng byte, không chuyển đổi. |

## Xác minh từng fixture
Ghép từng permalink SoundCloud với MP3 của tác giả bằng `logs/catalog-pairing-evidence.json`. Một bài chỉ được chấp nhận khi thỏa cả bốn điều kiện:
- SoundCloud `license=cc-by` và `policy=ALLOW`;
- duration theo đếm frame MP3 lệch không quá 1,5 s so với metadata SoundCloud;
- MP3 hợp lệ, CBR 320 kbps;
- SHA-1 được ghim.

| Bài (permalink scottbuckley/…) | Lệch duration | License trên SoundCloud | Quyết định |
|---|---|---|---|
| hiraeth-cc-by | +9 ms | cc-by | **Chấp nhận** |
| sentinel-cc-by | +25 ms | cc-by | **Chấp nhận** |
| incredulity-cc-by | +12 ms | cc-by | **Chấp nhận** |
| convergence-cc-by | +13 ms | cc-by | **Chấp nhận** |
| starfire-cc-by | +30 ms | cc-by | **Chấp nhận** |
| unraveling-cc-by | +12 ms | cc-by | **Chấp nhận** |
| phoenix-cc-by-1 | **+58.655 ms** | cc-by | **Loại**: MP3 trên trang tác giả là bản mix khác, không phải cùng bản ghi |
| aphelion-cc-by | +26 ms | **all-rights-reserved** | **Loại**: trường license trên SoundCloud mâu thuẫn với tiêu đề và trang tác giả |
| in-this-moment-cc-by | +20 ms | **all-rights-reserved** | **Loại**: lý do như Aphelion |

Bản **reupload** của người khác có cùng tên (ví dụ "Hiraeth - Scott Buckley · [Free Copyright-safe Music]") **không** được ghép theo tên. Kiểm thử UI xác nhận bài này bị từ chối (`screenshots/12-reupload-not-verified.png`).

## Phạm vi hỗ trợ (nói rõ)
Bài SoundCloud tải được là **file MP3 chính thức từ website của nghệ sĩ (scottbuckley.com.au)**, gắn với permalink SoundCloud qua catalog đã xác minh. Đây **không phải** tải trực tiếp từ máy chủ/CDN của SoundCloud. Giao diện xác nhận tải và file ghi nguồn đều ghi rõ điều này.

## Tham khảo
- yt-dlp `extractor/soundcloud.py`: file gốc chỉ có khi `downloadable && has_downloads_left`, nếu không thì phải đăng nhập (đối chiếu TASK 09D).
- NewPipeExtractor và soundcrowd (xem TASK 15/GITHUB_PROJECT_COMPARISON): chỉ stream. Soundcrowd dùng API chính thức với secret nhúng trong app.
- SoundCloud API Terms: ghi nguồn tác giả, không cung cấp lưu file hay nghe offline qua API.
- Trang tác giả: https://www.scottbuckley.com.au/library/hiraeth/ (đã đọc ngày 02/12/2026 bằng trình duyệt tích hợp) và trang "Using this music".
