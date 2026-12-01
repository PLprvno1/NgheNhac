# TASK 09 — Hoàn thiện giao diện và chất lượng sản phẩm
Thời gian thực hiện: 29–30/11/2026 (Asia/Bangkok). Project NgheNhac, Java/XML/ViewBinding. Kiểm chứng trên Pixel_4 Emulator API 37 x86_64; debug 1.0.

## Kết quả
**PASS trong phạm vi debug Emulator đã kiểm chứng; PARTIAL đối với nghiệm thu trên mọi thiết bị.** Đã sửa trực tiếp ứng dụng, build, cài và chạy thật; không tạo mockup thay cho sản phẩm.

- Home có bốn Quick Access, Continue Listening, Smart Playlist qua bộ chọn, nội dung cá nhân và discovery phía sau.
- Library ưu tiên bộ sưu tập/playlist; công cụ lưu trữ chuyển vào submenu.
- Search thống nhất nhãn Thiết bị, giữ tìm kiếm chủ động; thêm bố cục ngang để nút tìm và kết quả vẫn sử dụng được.
- Local, SoundCloud và YouTube giữ engine riêng hiện có, đồng bộ typography/shell; Mini Player và queue được giữ.
- Settings chia nhóm; About đọc phiên bản thật, attribution và license. Fixture/video mẫu chuyển vào Developer Tools debug.
- Artwork có cache RAM giới hạn, downsample, token callback theo lần bind; Favorite dùng payload; gộp refresh thư viện.
- Dark/Light/System, 320dp với font 1.3, landscape và animation scale 0 đã smoke test.

## Kiểm chứng
Build debug, 43 unit test và 13 instrumentation test đạt. Lint: 0 lỗi, 6 cảnh báo còn được giải thích. Phát YouTube IFrame thật; SoundCloud Widget có PLAY_PROGRESS và PAUSE thật. Chuyển OGG CC0 đã có từ TASK 07B sang MP3 bằng Android hiện tại; output 2.576.306 byte, file nguồn giữ SHA256. MP3 phát offline ở launcher, có notification.

Room vẫn **3**, integrity_check trả ok. Giữ nguyên từng dòng baseline: Favorite 1/1, playlist 2/2, playlist entry 22/22, cover 1/1, tác vụ tải 8/8. Có thêm một bookmark, một tác vụ chuyển đổi và các listening event do phát thực tế. Không reset DB hoặc xóa file cá nhân.

## Hiệu năng và phạm vi
Cold launch đơn lẻ 2437 → 2535 ms; PSS 96647 → 97091 KB. Không chứng minh tăng tốc startup. Jank giảm trong mẫu cuộn nhỏ nhưng không đủ kết luận tổng quát; xem PERFORMANCE_MEASUREMENTS.md.

Không thêm dependency, nguồn nhạc, backend, player, tài khoản hay dịch vụ trả phí. Một request Tavily search thật dùng 1 credit trong hạn mức free đã kiểm tra; không mua credit. Runtime không phụ thuộc PC. SoundCloud vẫn là tính năng debug foreground; không công bố khả năng tải trực tiếp mọi bài YouTube/SoundCloud.

Không build release/AAB, không commit/push, không chuyển TASK 10. Bản debug cuối đã cài lên Emulator. Báo cáo, ảnh thật và log chọn lọc nằm cùng thư mục; ZIP chỉ chứa các tài liệu này.

Xem TEST_RESULTS.md cho PASS/PARTIAL/NOT_TESTED; KNOWN_LIMITATIONS.md cho giới hạn; USER_ACTION_REQUIRED.md cho các bước demo.
