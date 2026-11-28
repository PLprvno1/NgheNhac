# TASK 04 – Hàng đợi và hệ thống phát nâng cao

**Trạng thái:** COMPLETED  
**Ngày kiểm thử:** 27/11/2026

## Audio cục bộ

- Queue Editor hiển thị bài hiện tại và thứ tự phát. Có Phát tiếp theo, Thêm vào hàng đợi, xóa từng mục, kéo thả, menu di chuyển và Xóa các bài sắp phát. Mỗi lần xuất hiện có ID riêng, kể cả khi cùng TrackKey.
- Shuffle dùng hoán vị Media3. Nút Tiếp đi theo thứ tự đang hiển thị và “Phát tiếp theo” chèn đúng vào thứ tự đó. Repeat hỗ trợ Tắt, Tất cả và Một bài. ExoPlayer điều khiển tự chuyển bài.
- Snapshot ghi queue, vị trí, Shuffle và Repeat ngoài luồng giao diện. Khi mở lại, nhạc khôi phục ở trạng thái Pause và bỏ qua URI không còn đọc được. Room vẫn ở schema 1.
- Mini Player, Full Player, Queue Editor và system media controls dùng cùng MediaSession. Smoke test giữ nhạc khi rời app, tắt màn hình và đổi theme. [Kiến trúc](PLAYBACK_ARCHITECTURE.md) · [Hành vi hàng đợi](QUEUE_BEHAVIOR.md)

## Video YouTube

Một phiên giữ tối đa 25 video đã tải. IFrame nhận danh sách ID video qua `cuePlaylist`. Trên emulator, video thứ nhất phát, nút Tiếp chuyển và phát video thứ hai, nút Trước quay về. Đi ra ngoài app tháo IFrame. Khi trở lại, video chờ thao tác phát. Native audio tạm dừng và giữ queue, bài hiện tại cùng vị trí. Luồng live kiểm tra từ Trang chủ. Search, Channel và Playlist dùng chung đường vào và đã được rà ở mã. [IFrame API](https://developers.google.com/youtube/iframe_api_reference) · [Yêu cầu chức năng tối thiểu](https://developers.google.com/youtube/terms/required-minimum-functionality)

## Kiểm thử và chi phí

Build debug thành công. **3 unit test và 2 instrumentation test đạt.** Lint báo 0 lỗi và 12 cảnh báo. Smoke test kiểm tra queue rỗng, một mục và mục trùng, kéo thả, ba chế độ Repeat, khôi phục sau Force Stop, bỏ qua tệp thử nghiệm bị đổi tên và playback khi tắt màn hình. FLAC và M4A/AAC tổng hợp đều được nhập qua SAF, tải metadata, phát, tạm dừng và tua.

ADB ghi **2 lượt `videos.list` và 0 lượt `search.list`**. Cả hai request Data API dùng để tải mục nổi bật trên Home ở các lần chạy khác nhau. Chi phí phát sinh **0 đồng**. Có tám ảnh chụp thật từ emulator. [Kiểm thử, log và ảnh](TEST_RESULTS.md)

## Giới hạn

Thao tác xóa bảo vệ mục hiện tại. Đổi thứ tự tập trung vào phần sắp phát. Với YouTube, phiên lấy các video nguồn đã tải và dùng điều khiển trước/sau. Tự chuyển sau khi video YouTube kết thúc chưa được đo trực tiếp. Phiên không có màn danh sách chọn tùy ý, thao tác loop hay shuffle riêng. Quyền nhúng và khả năng phát phụ thuộc video, khu vực và phiên. Kiểm thử trên Pixel_4 Emulator. Tai nghe và ngắt Audio Focus trên thiết bị thật chưa được kiểm thử.

## Đề xuất TASK 05

Hoàn thiện Now Playing với bố cục thích ứng, hiển thị đầy đủ metadata và artwork. Giữ Full Player và Queue Editor dựa trên state MediaSession đã kiểm thử, rồi đo lại khả năng tiếp cận với cỡ chữ lớn.
