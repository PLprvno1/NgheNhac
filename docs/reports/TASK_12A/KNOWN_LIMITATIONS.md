# Known limitations
01/12/2026.
- Tải mới, converter/file reconciliation sâu không thuộc TASK12A; U17 vẫn dành TASK13.
- Search live thử query cụ thể; không chứng minh mọi bài/playlist có thể embed hay tải. Không gọi hàng loạt để kiểm quota.
- Race test kiểm generation và khả năng quay lại sau worker blocked, không chứng minh mọi scheduling interleaving.
- Smart Mix test kiểm track thật/unique và action; không đo chất lượng gợi ý bằng nghiên cứu người dùng. Wrapped không chỉnh lịch sử thật để ép số liệu.
- Chưa thao tác system document picker, nhập cover tùy ý, chia sẻ ra app ngoài, xóa toàn bộ history thật, revoke consent, hoặc mọi lựa chọn sort/filter; giữ dữ liệu người dùng.
- Emulator không thay cho Bluetooth/headset/OEM/loa vật lý hoặc TalkBack acceptance.
- Playback tests tạo history/listening events mới và cập nhật thời gian nghe. Dữ liệu ban đầu cần đối chiếu PK trong room-preservation.json; không reset DB.
- Những mục PARTIAL/NOT_TESTED trong matrix là giới hạn thực tế, không tự coi PASS từ screen launch.

Lưu ý dữ liệu local: thư viện ban đầu có cả file demo của các task trước (ví dụ TASK04B-Local-Tone, 05B A/B). Luồng E2E dùng file hiện có theo phạm vi TASK12A; đây không phải phép nghiệm thu tải mới hay tìm bài online tương ứng. Dữ liệu demo cũ được giữ vì thuộc baseline Room; fixture playlist/track tạo riêng trong TASK12A đã dọn về 0.
