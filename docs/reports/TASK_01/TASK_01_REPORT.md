# TASK 01 — Nền tảng ứng dụng

**27/11/2026 · COMPLETED**

Ứng dụng Java/XML có bốn tab Trang chủ, Tìm kiếm, Thư viện và Yêu thích, cùng các màn phát audio, YouTube và Cài đặt. Home hiển thị lượt nghe cục bộ gần đây do playback thật ghi nhận. MaterialToolbar, BottomNavigationView, Options Menu, ContextMenu, SubMenu sắp xếp, Intent và chuyển cảnh fade tạo nền cho các yêu cầu môn học.

## Kiến trúc

`MainActivity` quản lý điều hướng. SearchViewModel giữ trạng thái và gửi yêu cầu qua MusicRepository, LocalMusicProvider hoặc YouTubeMusicProvider. MusicTrack và TrackKey phân biệt nguồn, metadata thiếu và capability phát. Dữ liệu YouTube tìm kiếm ở bộ nhớ phiên. Dữ liệu thư viện cục bộ dùng Room với schema version 1. [Kiến trúc](ARCHITECTURE.md) · [Schema](DATABASE_SCHEMA.md)

Media3 dùng một ExoPlayer trong MediaSessionService. MediaController đồng bộ AudioPlayer, Mini Player và thẻ media Android. Khi vào IFrame, native audio được pause và session không nhận lệnh phát trong lúc video foreground. Thoát video giữ audio ở trạng thái pause để người dùng tự quyết định phát tiếp. [Changelog và dependency](CHANGELOG.md)

## Kiểm thử

Build debug và APK test, lint, kiểm tra dependency, 3 unit test và cài Pixel_4 thành công. Đã thử cả bốn tab, menu, nhập SAF, MediaStore, favorite còn sau khi mở lại ứng dụng, Play/Pause/Resume/Seek, Next/Previous, play nền, điều khiển từ thẻ media, tắt màn hình và WAV ngoại tuyến. [Kết quả và bằng chứng](TEST_RESULTS.md)

Hồi quy YouTube đạt **2/2** từ kết quả thật, mỗi truy vấn 10 kết quả. Chuyển tab hoặc tái tạo Activity vẫn giữ kết quả. Native audio tạm dừng trước khi IFrame phát và vẫn tạm dừng khi trở lại. Dùng **2 lượt search.list và 2 lượt videos.list**. Key LAB vẫn ở tệp cục bộ bị Git bỏ qua.

## Phạm vi và TASK 02

Chi phí phát sinh **0 đồng**. Playlist hiện có schema và danh sách đọc thật. CRUD playlist, Design System, Mini/Full Player hoàn chỉnh và kiểm thử thiết bị thật dành cho bước tiếp theo. TASK 02 nên thiết kế typography, màu, spacing và các trạng thái tải/rỗng/lỗi trước, rồi áp dụng vào View/XML và kiểm tra trên nhiều cỡ màn hình. [Việc cần người dùng thực hiện](USER_ACTION_REQUIRED.md)
