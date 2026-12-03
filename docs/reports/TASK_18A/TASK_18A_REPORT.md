# TASK 18A – UI/UX Polish

Baseline là TASK 16. Thiết bị: Pixel_4 (`emulator-5554`, Android 17). Ứng dụng vẫn dùng Java/XML, Material 3, Room v3 (schema không đổi) và Media3. Không thêm dependency.

## 1. Vấn đề UI trước khi sửa (từ ảnh chụp thực tế)

| # | Màn hình | Vấn đề |
|---|---|---|
| 1 | Toàn app | Có **3 kiểu chip** khác nhau. Home dùng chip Filter có dấu ✓ và màu container. Search dùng nền panel, không viền, gần như chìm trên nền tối. Library dùng một kiểu thứ ba. |
| 2 | Library, Favorites, Nhạc đã tải | Ô tìm kiếm **không có icon**, khác ô Search. Nhạc đã tải còn dùng `EditText` gạch chân kiểu cũ. |
| 3 | Home | "Xem tất cả" là một nút nằm riêng một dòng dưới tiêu đề "Nghe gần đây", tốn chỗ và lệch quy ước. |
| 4 | Search | Trạng thái kết quả và "Làm mới kết quả" chiếm 2 dòng. Hàng kết quả thụt vào 12 dp so với tiêu đề. Subtitle 2 dòng bị cắt ("Soun…") nên tên bài bị ép hẹp. |
| 5 | Full Player | Tiêu đề 26 sp, tối đa 3 dòng, đẩy nút điều khiển xuống. Ở **màn hình ngang**, ảnh bìa chiếm gần hết chiều cao, phải cuộn mới thấy nút Phát. |
| 6 | Queue | Mỗi hàng lặp lại nhãn "Sắp phát" hoặc "Bài hiện tại", trùng với tiêu đề nhóm. Danh sách dài và rối. |
| 7 | Library (Tất cả) | 4 lối tắt (Nhạc đã tải, Yêu thích, Nghe gần đây, Playlist thông minh) dùng **cùng một ảnh placeholder**, khó phân biệt. |
| 8 | Wrapped, Cá nhân hóa | Nút kiểu **outlined**, lệch với nút tonal của phần còn lại. |
| 9 | Hàng bài hát | Subtitle cho phép 2 dòng, làm chiều cao hàng không đều. |

## 2. Design System sau chỉnh sửa

- **Màu:** giữ nguyên palette `ds_*` (Light/Dark) và accent xanh lá. Không thêm gradient mới.
- **Chip lựa chọn:** chỉ còn **1 kiểu**, gồm style XML `Widget.NgheNhac.Chip.Choice` và helper `Ui.styleChoice(Chip)`.
  - Nền `source_fill`: được chọn thì `ds_primary`, chưa chọn thì `ds_panel`.
  - Viền 1 dp `chip_stroke`: được chọn thì `ds_primary`, chưa chọn thì `ds_line`.
  - Chữ `source_ink`, không có dấu ✓, touch target tối thiểu 48 dp.
  - Áp dụng cho Home, Search, Library và sheet Tốc độ phát.
- **Ô tìm kiếm:** `Widget.NgheNhac.Search`, có icon tìm kiếm ở đầu và nút xóa ở cuối, dùng ở Search, Library, Favorites và Nhạc đã tải.
- **Typography:** thêm `TextAppearance.NgheNhac.PlayerTitle` (24 sp, đậm, tối đa 2 dòng). Các cấp Display, Screen, Section, Track, Body và Caption giữ nguyên.
- **Hàng danh sách:**
  - Subtitle 1 dòng.
  - Thụt lề 8 dp ở hàng bài hát và 4 dp ở hàng kết quả trực tuyến, để ảnh bìa thẳng với tiêu đề màn hình.
  - Ảnh bìa kết quả trực tuyến 56 dp.
- **Tiêu đề kèm hành động:** tiêu đề nhóm và nút phụ ("Xem tất cả", "Làm mới kết quả") nằm cùng một dòng, nút ở bên phải.
- **Nút phụ:** dùng tonal `ds_raised` + `ds_ink` ở mọi nơi, kể cả nút sinh bằng code ở Wrapped và Cá nhân hóa.
- **Icon lối tắt:** Library dùng cùng icon và màu với ô nhanh ở Home: tải xuống/xanh dương, tim/tím, lịch sử/hổ phách, phát/hồng.
- **Insets, status bar và navigation bar:** giữ cơ chế `Ui.applySystemInsets` hiện có. Không phát hiện lỗi chồng lấn trong phạm vi đã kiểm tra.

## 3. Màn hình đã cải thiện

| Ưu tiên | Màn hình | Thay đổi |
|---|---|---|
| P0 | Home | Chip thống nhất; "Nghe gần đây" và "Xem tất cả" cùng một dòng. |
| P0 | Search | Chip thống nhất; trạng thái, Thử lại và Làm mới gộp 1 dòng (dọc và ngang); hàng kết quả rộng hơn, subtitle 1 dòng. |
| P0 | Library | Ô tìm có icon; chip thống nhất; icon riêng cho 4 lối tắt; hàng bài hát gọn hơn. |
| P0 | Full Player | Tiêu đề 24 sp, tối đa 2 dòng; thêm `layout-land` 2 cột (ảnh bìa bên trái, điều khiển bên phải). |
| P0 | Queue | Ẩn nhãn trùng với tiêu đề nhóm. TalkBack vẫn đọc trạng thái "Bài hiện tại"/"Sắp phát" qua `stateDescription`. |
| P0 | Mini Player | Không cần sửa: bố cục, tiến trình và nút đều ổn ở cả Light và Dark (kiểm tra bằng ảnh). |
| P1 | Favorites, Nhạc đã tải | Ô tìm theo Design System. |
| P1 | Wrapped, Cá nhân hóa | Nút tonal thống nhất. |
| P1/P2 | Download Manager, Lịch sử, Settings, Equalizer, Lyrics, Sleep Timer | Đã kiểm tra bằng ảnh, không lệch Design System nên không sửa. Sheet Tốc độ phát dùng helper chip chung. |

## 4. Quyết định thiết kế

- **Sửa trong hệ thống resource sẵn có, không viết lại màn hình.** Đổi ít, ít rủi ro chức năng, và không chạm vào resolver hay Recommendation.
- **Không xóa nút nào khỏi hàng kết quả** (Yêu thích, Tải xuống, Thao tác). Thay vào đó lấy thêm chỗ cho chữ bằng cách giảm lề và rút subtitle còn 1 dòng.
- **Chip được chọn dùng nền màu nhấn và không có dấu ✓.** Như vậy đủ rõ, đồng nhất, và tránh chip đổi bề rộng khi chọn.
- **Queue:** thông tin trùng được bỏ khỏi giao diện nhưng vẫn giữ cho TalkBack.
- **Màn hình ngang của Player:** dùng layout riêng cùng bộ id nên ViewBinding và logic không đổi.
- Không thêm animation mới; chỉ giữ hiệu ứng nhẹ sẵn có (crossfade ảnh bìa, ripple).

## 5. Ảnh trước/sau (`screenshots/`)

| Ảnh | Nội dung |
|---|---|
| `01-home-truoc-sau.png` | Home |
| `02-search-soundcloud-truoc-sau.png` | Search SoundCloud |
| `03-library-truoc-sau.png` | Library (icon lối tắt, ô tìm) |
| `04-full-player-truoc-sau.png` | Full Player (nhạc local và SoundCloud) |
| `05-queue-truoc-sau.png` | Queue |
| `06-mini-player-playlist-sau.png` | Mini Player, Playlist Detail, Download Manager |
| `07-light-theme-sau.png` | Light theme: Home, Library, Player, Queue |
| `08-landscape-player-truoc-sau.png` | Full Player màn hình ngang |
| `09-p1-p2-sau.png` | Wrapped (nút tonal), Lyrics, Sleep Timer (Dark) |

## 6. Build, test, lint (chi tiết trong `TEST_RESULTS.md`)

| Profile | Build | Unit | Lint | Instrumentation TASK 18A |
|---|---|---|---|---|
| Demo | PASS | 92/92 | 0 lỗi / 11 cảnh báo (bằng baseline) | 4/4 PASS |
| Standard | PASS | 92/92 | 0 lỗi / 11 cảnh báo | 4/4 PASS |

E2E Home → Search SoundCloud → Full Player → Mini Player → Queue → Library → Playlist: **PASS**. Smoke test nhạc local: **PASS**. Download Manager: **PASS**.

## 7. Màn hình chưa kiểm tra

Xem `TEST_RESULTS.md` mục NOT_TESTED. Chưa kiểm tra: Visualizer, Personalization (trang Smart Playlist chi tiết), Listening Stats, About, YouTube player, chế độ chọn nhiều bài trên giao diện mới, và thiết bị thật hoặc màn hình khác Pixel 4.

## 8. APK bàn giao

Demo debug `app/build-demo/outputs/apk/debug/app-debug.apk`, SHA-256 `c8fcd9709a6208f2d93f77362e5c5e46b38720b1c55b7d75300a877680c0492c`. APK này đã được cài lại trên Pixel_4 và hash trên máy khớp.
