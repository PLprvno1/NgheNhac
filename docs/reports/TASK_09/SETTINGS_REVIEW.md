# Cài đặt và About
## Nhóm cuối
- **Giao diện:** Sáng/Tối/Theo hệ thống, Dynamic Color hiện có; không thêm animation toggle giả.
- **Nghe nhạc:** Equalizer, Visualizer, dùng engine/session hiện có.
- **Thư viện/lưu trữ:** Quét/nhập nhạc qua OfflineMusic, Download Manager; quyền truy cập và dung lượng tại màn nhạc thực.
- **Cá nhân hóa:** Mở thiết lập đề xuất hiện có và Wrapped. Refresh/reset/history vẫn ở màn nghiệp vụ tương ứng.
- **Thông tin:** About, privacy/YouTube consent, Developer Tools chỉ debug.

About hiển thị logo/tên, versionName thật từ PackageManager (1.0), mô tả, phân biệt offline/background và provider foreground, attribution/privacy. Không bịa tác giả, không đường dẫn máy dev trên UI, không hiển thị API key.

License đọc asset local ở worker, không request mạng: AndroidX/Room/Media3/Material theo Apache2 và văn bản LAME LGPL. Đã đối chiếu third_party/lame/README.md cùng COPYING: LAME4 theo GNU Library GPL **v2 hoặc mới hơn**, không ghi nhầm LGPL2.1. Hai ABI arm64-v8a/x86_64 có libmp3lame.so và wrapper libnghenhac_encoder.so hiện có, không thêm native dependency. Source/archive/provenance từ TASK07B được giữ, không gỡ license.

DeveloperToolsActivity trong src/debug, exported=false; release không có Activity này và nút ẩn theo BuildConfig.DEBUG. Không build release để nghiệm thu. Privacy là cơ chế đang có, không bật quyền Android tự động.
