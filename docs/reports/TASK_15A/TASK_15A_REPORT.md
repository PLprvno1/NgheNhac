# TASK 15A – SoundCloud Download & Offline Playback

**Ngày:** 02/12/2026
**Baseline:** `32f55a3` cùng các thay đổi chưa commit của TASK 15. Không commit, push hay release.
**Trạng thái:** **PASS, phạm vi giới hạn.** Tải được bài SoundCloud từ **nguồn tải chính thức của nghệ sĩ**, gắn với permalink SoundCloud qua catalog đã xác minh. Tải file gốc **trực tiếp từ SoundCloud vẫn BLOCKED** (cần đăng nhập, hoặc uploader đã tắt tải).

## Kết quả
- Ba đường tải SoundCloud đều đã kiểm thử thật trên Pixel_4 và cùng dẫn vào Download Manager, Offline Library có sẵn:
  - Search: nút Tải xuống trên thẻ bài.
  - Saved Links: nút "Tải xuống" trong dialog link.
  - Full Player: menu "Tải xuống" khi đang stream.
- Bản tải mới (Hiraeth, Sentinel, Incredulity, Unraveling, Starfire):
  - MP3 gốc 320 kbps của tác giả, **SHA-1 trùng từng byte**.
  - Duration khớp SoundCloud trong khoảng 30 ms.
  - Có title, artist và artwork (lưu riêng).
  - Có file ghi nguồn CC BY 4.0 và permalink.
- Chỉ đánh dấu COMPLETED khi file hợp lệ. Cancel, mất mạng và sai checksum đều dọn file tạm và không công bố file. Retry, dedup và phát hiện file bị xóa hoạt động.
- Phát được khi **không có mạng**, kể cả khi tắt màn hình. Local-first: mở lại link SoundCloud thì phát file đã tải, không stream.
- Bài không có nguồn hợp lệ bị từ chối với lý do cụ thể bằng tiếng Việt. Bản reupload trùng tên không bị ghép nhầm.
- TASK 15 không hỏng: test stream 8/8 đạt (thêm Sleep Timer và ownership); vừa stream vừa tải đạt.

## Phương án và kết luận
Chi tiết trong [SOUNDCLOUD_DOWNLOAD_RESEARCH](SOUNDCLOUD_DOWNLOAD_RESEARCH.md):
- **A. File gốc SoundCloud:** BLOCKED.
- **B. Nguồn của nghệ sĩ:** PASS.
- **C. Lưu HLS:** không áp dụng (không có quyền lưu offline).
- **D. Kho có giấy phép:** giữ nguyên.
- **E. Chuyển đổi:** pipeline có sẵn, không cần cho MP3.

9 bài được thử ghép: 6 bài chấp nhận, 3 bài bị loại có căn cứ (bản mix khác, hoặc license trên SoundCloud là `all-rights-reserved`).

## Thay đổi
Xem [CHANGELOG](CHANGELOG.md), [DOWNLOAD_ARCHITECTURE](DOWNLOAD_ARCHITECTURE.md) và [DOWNLOAD_CAPABILITY_MATRIX](DOWNLOAD_CAPABILITY_MATRIX.md). Không thêm dependency, không đổi schema Room, không sửa resolver stream của TASK 15.

## Build / test / lint
Demo và Standard đều build thành công, unit test **78/78**, lint **0 lỗi / 11 cảnh báo** (bằng baseline):
- **Instrumentation TASK 15A:** Demo 9/9; Standard 7 PASS + 2 skip có chủ ý.
- **Suite toàn bộ:** không có regression cố định so với baseline (Demo có 1 test legacy lỗi ngẫu nhiên do timing UI, đạt khi chạy lại).

Chi tiết trong [TEST_RESULTS](TEST_RESULTS.md) và [DOWNLOAD_EXPERIMENT_RESULTS](DOWNLOAD_EXPERIMENT_RESULTS.md).

## Bảo toàn dữ liệu
Room schema v3, `integrity_check=ok`. Mọi bản tải, ảnh bìa và Saved Link fixture của TASK 15A đã được dọn; dữ liệu của người dùng còn nguyên. Các dòng test trong `local_tracks` và lịch sử nghe đã được xóa theo đồng ý của người dùng, nên Room trở về đúng số liệu trước TASK 15A (15 / 15 / 88). APK Demo cuối đã được cài lại trên Pixel_4 (SHA-256 `06438ba1…` khớp).

## Còn tồn đọng
Xem [KNOWN_LIMITATIONS](KNOWN_LIMITATIONS.md):
- Catalog phải xác minh thủ công từng bài.
- Tải trực tiếp từ SoundCloud cần credentials.
- Chưa kiểm thử thiếu dung lượng và thiết bị thật.

Dừng tại TASK 15A.
