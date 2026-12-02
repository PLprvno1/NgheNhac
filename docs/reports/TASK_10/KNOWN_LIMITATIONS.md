# Giới hạn và trạng thái nghiệm thu

TASK10 đạt các sửa lỗi được kiểm, nhưng **PARTIAL cho toàn bộ acceptance35case**; không tuyên bố kiểm đủ mọi nguồn/thiết bị.

Có sẵn từ trước:
- SoundCloud direct download BLOCKED; task này không triển khai lại.
- YouTube/SoundCloud foreground, không background/notification/native queue; quyền nhúng và mạng tùy dịch vụ.
- Android37/x86_64 emulator; arm64/device thật/minSdk24 chưa thực thi.
- Năm lint warnings hiện có còn; không nâng SDK/AGP/Media3 để đổi số liệu.

Giới hạn TASK10:
- State online là readonly projection, không universal controls; YouTube position/duration/speed vẫn unknown hoặc do IFrame riêng cung cấp, không giả lập.
- Không heap profiler/leak detector, peak RAM, benchmark library lớn hoặc queue5000.
- Force-stop/process recreation đã kiểm; reboot/low-memory kill và service recreation độc lập không đủ bằng chứng riêng.
- Bluetooth/headset/noisy physical path chưa kiểm; media_session dispatch chỉ chứng minh system command route.
- Theme/screen smoke không chứng minh mọi thao tác CRUD Favorite/Playlist/SmartPlaylist/Wrapped. Các unit/domain test cũ có chạy lại nhưng không dùng làm thay thế toàn bộ UI acceptance.
- Mất mạng kiểm trước YouTube load và bounded error, chưa đo mọi kiểu mất mạng giữa track SoundCloud hoặc reconnect/captive portal.
- Hàng đợi lớn/empty mọi lệnh, natural Repeat completion và thao tác queue stale mọi race chưa kiểm hết.
- Source transitions controlled không đồng nghĩa đã phát audio live ở cả6hướng. Live source test có YT PLAY sau tap và SC progress, native parked, roundtrip YT↔SC; các hướng còn lại ghi PARTIAL.
- Có lỗi mới trong quá trình triển khai (null projection single video) và harness failures; đã sửa và giữ log. Không để lại lỗi đó để bàn giao.

- Video vxZL0Fizx-E c? l??t IFrame PLAY nh?ng content clock kh?ng t?ng trong15s; nguy?n nh?n media/network/service ch?a x?c ??nh. Video87FGM0_3QZE ??t clock v? state1. Kh?ng tuy?n b? m?i video YouTube ?? ?n ??nh; log FAIL ???c gi?.
