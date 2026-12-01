# TASK 08 – Cá nhân hóa, Smart Playlist và NgheNhac Wrapped

Ngày thực hiện: 29/11/2026. Project: F:\NgheNhac. Chi phí dịch vụ bổ sung: **0 đồng**.

## Kết quả

**PASS**: Recommendation Engine trên thiết bị; Home cá nhân hóa và Offline; năm Smart Playlist; phát và lưu snapshot qua hệ thống sẵn có; sáu trang Wrapped, bốn kỳ, preview và chia sẻ PNG; cài đặt bật/tắt, làm mới, loại trừ/hoàn tác/đặt lại. Room giữ **schema 3 → 3**.

Build debug, unit test, lint và instrumentation có mục tiêu đều đạt. Có **43 unit test**, **3 instrumentation test** được chạy, lint **0 lỗi / 14 cảnh báo**. Không chạy lại toàn bộ instrumentation của các TASK trước.

Các màn mới dùng Java, XML và ViewBinding, ViewModel/LiveData, Material và RecyclerView hiện tại. Không thêm dependency, backend, analytics, tracker, database hay ExoPlayer.

## Bằng chứng từ Emulator

Pixel_4 API 37, x86_64. Thư viện đọc được 19 bài trong lần chụp Daily Mix. Lưu một bản sao mang tên **TASK 08 - Daily Mix**, 19 bài; đây là snapshot của file thật đang có trên Emulator, không phải lịch sử được tạo giả.

Đối chiếu cùng thời điểm: **561.452 ms** nghe, **6** lượt đủ điều kiện. Statistics: **09:21**, **2** bài và **1** nghệ sĩ đủ điều kiện; Wrapped: **9,4 phút / 6 lượt**. Chênh lệch giữa phút thập phân và mm:ss là cách hiển thị. Dữ liệu chỉ ghi nhận từ 28/11 đến 29/11/2026, không phải tổng kết cả năm sử dụng.

| Dữ liệu Room | Trước | Sau smoke local |
|---|---:|---:|
| Schema | 3 | 3 |
| Favorites | 1 | 1 |
| Playlist | 1 | 2 |
| Playlist entries | 3 | 22 |
| Cover playlist | 1 | 1 |
| Listening Events | 48 | 50 |
| Download tasks | 8 | 8 |
| Local track metadata | 8 | 20 |

Các hàng Favorites, playlist, entries, cover và download cũ được đối chiếu bằng hash tại máy và vẫn tồn tại nguyên vẹn. Hai event mới đến từ thao tác phát thật. Metadata local tăng do lưu snapshot qua transaction ensureTrack hiện có; số hàng metadata không đồng nghĩa số file đọc được.

## Giới hạn nghiệm thu

Smoke YouTube xác nhận IFrame hiển thị và sẵn sàng điều khiển; **NOT_TESTED** phát video đến hết. SoundCloud Widget **PASS** READY và tiến độ phát thật; thao tác pause cuối smoke bằng UIAutomator **PARTIAL** vì dump giao diện timeout, đã quay về Home. Không sửa hai playback engine online.

**NOT_TESTED** gửi PNG đến người nhận bên ngoài, thiết bị thật, chạy native arm64 và thư viện rất lớn. Không commit/push, không release APK/AAB, không TASK 09. Xem TEST_RESULTS.md và KNOWN_LIMITATIONS.md.
