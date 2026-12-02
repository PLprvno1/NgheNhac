# Known limitations
TASK12 chưa đạt full acceptance. Chưa thao tác mọi button/menu; chưa có E2E tải mới/online search/play/playlist/favorite xuyên màn. Online live, missing-file/offline network và queue regression mới còn thiếu.
Emulator không chứng minh audio output trên loa, Bluetooth/headset, OEM lifecycle hoặc accessibility screen reader.
Callback lifecycle fix được source review; chưa có race test riêng.
Các test dùng file local đang có, không nghiệm thu tải mới. Listening events/last playback có thể thay đổi theo test thực.
Automatic lyrics giữ deferred; không thêm nguồn/API.
