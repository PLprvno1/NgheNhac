# Kết quả kiểm thử TASK 09C

## Ca nghiệm thu thật: PASS
Nguồn duy nhất cho file mới: YouTube video vxZL0Fizx-E → audio locator first-party trả trong Android. Không mapping media khai báo trước; video ID hằng trong test chỉ là input URL của ca nghiệm thu.

Test: Task09CYouTubeDirectTest#directUrlProducesNewMp3OnAndroid, bật argument task09cDownload=true. [Instrumentation output](logs/download.log): OK (1 test), 85,088 giây.

| Bước | Bằng chứng |
|---|---|
| Không nhận file cũ | Assert direct namespace chưa có row trước khi bắt đầu; createdAt >= thời điểm test |
| Video hiện tại → canonical URL | Nút Tải MP3 trong YouTubePlayerActivity, verifier IFrame; DIRECT_BEGIN đúng ID |
| Extractor trên Android | Python3.13.16, yt-dlp2026.11.23; playability OK, response_video_id khớp |
| Descriptor thực | CANDIDATE, first_party=true, mapping=false, challenge_processed=false |
| Tải media | HTTP302 → 200, không fallback |
| Pipeline cũ | CONNECTING, DOWNLOADING, CONVERTING, VALIDATING_OUTPUT, SAVING, COMPLETED |
| Output mới | 2.776.310 byte, audio/mpeg, frame MPEG192 kbps,115.670 ms |
| MediaStore | Music/NgheNhac/, is_pending=0, size khớp |
| Nhạc đã tải | Download row COMPLETED và local_tracks tăng22→23; mở qua OfflineMusicActivity |
| Offline | WiFi/mobile data đều tắt, active network=null; native player playing |
| Home | position1148→2152 ms |
| Tắt màn hình | position2576→3486 ms |
| Notification | Active notification tồn tại |
| Dữ liệu | Room integrity ok; các hàng cũ nguyên vẹn; snapshot XML hợp lệ |

Không đo âm thanh loa vật lý: emulator được chạy với no-audio, nghiệm thu bằng file/frame/MediaStore/native playback state và position.

## Build và unit
- Opt-in: assembleDebug, assembleDebugAndroidTest, testDebugUnitTest, lintDebug PASS; [build.log](logs/build.log).
- Normal không Python/direct flags: assembleDebug, testDebugUnitTest, lintDebug PASS; [normal-build.log](logs/normal-build.log).
- Khôi phục output build opt-in: assembleDebug, assembleDebugAndroidTest, lintDebug PASS; [final-build.log](logs/final-build.log).
- Unit53/53, zero failure/error/skip. Ba test mới kiểm phạm vi googlevideo, URL cần bảo vệ/expired/foreign/duplicate và redirect identity/itag. URL giả trong unit chỉ kiểm validator, không được dùng để tải hoặc nghiệm thu media.
- Lint0 errors,5 warnings hiện có: guideline landscape, WebViewJS, merge-root, nested weights; không suppress hoặc nâng dependency để làm sạch số liệu.

## Chẩn đoán trước lượt nghiệm thu
1. Prototype web response: “The page needs to be reloaded”.
2. Đọc đủ public visitor metadata: playability OK nhưng không URL audio trực tiếp ở web response.
3. Bổ sung số đếm format để phân biệt server response với extractor output.
4. Mặc định upstream JS-less trả URL nhưng process=False chưa gán protocol; bộ lọc loại nhầm. Sửa chấp nhận protocol=None nếu URL thực là HTTPS, vẫn kiểm toàn bộ phạm vi ở Java.
5. Cấu hình cuối tạo file thật như bảng trên. Không dùng kết quả OK của diagnostic-only test làm PASS download.

## Giới hạn kiểm thử
Một video, một lần download cuối, không stress/mass download. Chưa kiểm video private/age/DRM/challenge bằng tải thật; bộ lọc chủ động từ chối các descriptor ấy. Không xóa file test cũ, không reset app/data, không chuyển user. WiFi/mobile được bật lại, màn hình được đánh thức; playback được pause sau test.
