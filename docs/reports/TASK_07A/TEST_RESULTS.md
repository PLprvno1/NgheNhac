# Kết quả kiểm thử

| Phạm vi | Trạng thái | Bằng chứng |
|---|---|---|
| Build, unit, lint | PASS | assembleDebug, testDebugUnitTest, lintDebug, assembleDebugAndroidTest. 35 unit test, 0 lỗi lint, 16 cảnh báo. |
| Instrumentation | PASS | 6/6 trên Pixel_4. Room 2 → 3 và chuỗi 1 → 2 → 3. Kiểm tra codec, tải có thật, Audio Tools và thống kê Room. |
| HTTPS và tệp MP3 | PASS | BWV 846, 4.028.703 byte, SHA-256 đối chiếu byte với tệp nguồn. MIME audio/mpeg, Android đọc 254224 ms, MediaStore Music/NgheNhac/, ID ổn định. |
| Tiến độ, hủy, mất kết nối, retry và ra Home | PASS | UI báo byte/tổng tải. Hủy được ghi nhận, ngắt mạng sinh trạng thái lỗi. Retry chạy tiếp khi về launcher và hoàn tất. Xóa riêng bản thử với hộp xác nhận. |
| Đối chiếu tác vụ gián đoạn | PASS với fixture | Room in-memory ở trạng thái DOWNLOADING khôi phục thành FAILED sau khởi tạo repository. Stage biến mất, giữ lượt thử và không tự tải lại. |
| Codec và chuyển mã | PARTIAL | Xác minh MP3, loại WAV đổi đuôi, không chuyển mã định dạng khác. |
| Xử lý file đã tải | PASS | Bản đã hoàn thành có đúng một TrackKey offline và không tạo bản sao giữa MediaStore và Download Manager. |
| Scanner, quyền, SAF, xóa tệp kiểm thử | PASS | FLAC tự tạo trong Download được đọc cùng MP3/WAV ở Music. Từ chối quyền vẫn đọc MP3 của app. Chọn FLAC bằng SAF, grant lại thấy 1 bản, xóa fixture và quét lại loại mục thất lạc. |
| Offline, Home, Cài đặt, screen off | PASS | No active default network. Vị trí 1091 → 6721 → 12062 → 19397 ms. Khi màn hình Asleep, luồng audio vẫn started. |
| MediaSession notification và queue | PASS | Chạm Pause ở bảng thông báo trả PAUSED tại 42384 ms. Next/Previous chuyển rồi quay về đúng BWV 846. |
| Recents và Force Stop khi phát nhạc | PASS | Vuốt bỏ task giữ MediaSession và AudioTrack đang phát. Force Stop dừng session, lần mở sau khôi phục BWV 846 paused tại 56751 ms. |
| Search online và widget | PASS | YouTube Search mở IFrame PLAYING. SoundCloud Search mở Widget và có PLAY_PROGRESS. Tap Không khả dụng không sinh job. Hộp thoại bookmark mở từ hàng hành động mới. |
| Quyền tải trực tiếp online | BLOCKED | Chưa có tệp độc lập được cấp quyền tương ứng cho các video/track thử. |
| Chuyển từ YouTube sang offline | PASS | Android chỉ có một luồng media started khi BWV 846 bắt đầu. |
| Mid-file Media3 và Listening Events | PASS | Room v3 lưu nghe thật cho file BWV 846, quan sát 2 event và 178497 ms trong phiên kiểm chứng. |
| Audio Tools trên tệp đã tải | PASS | Equalizer 5 dải, FFT đỉnh 6 ở đoạn kiểm thử của BWV 846 và Sleep Timer dừng ở ranh giới tự nhiên. |
| Thiết bị ngoài lab | NOT_TESTED | ARM, Android 7–9, thẻ nhớ vật lý và ngủ sâu kéo dài. |

Không có reverse port trong phiên kiểm thử. APK debug tăng từ 13202207 lên 13231847 byte, tương đương 29640 byte. Không thêm dependency hoặc binary native. Chi phí 0 đồng.

