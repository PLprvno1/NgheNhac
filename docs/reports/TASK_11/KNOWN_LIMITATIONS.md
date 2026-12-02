# Known limitations

- Chỉ launch MainActivity được chạy mới trong TASK11; các luồng chức năng dựa trên TASK10 reports, không chạy lại mọi screen.
- Quota/account-plan thực tế không được truy vấn; số quota trong API audit là mức tài liệu công khai.
- YouTube Data API key và Tavily key có thể bị trích APK nếu nhúng client-side; cần key restriction/review deployment posture. Không tiết lộ keys.
- IFrame/Widget embed support không chứng minh playback all content/devices.
- SoundCloud API search/stream permissions và quota phụ thuộc client; Tavily result không bảo đảm quyền hoặc tài nguyên còn sống.
- yt-dlp/Chaquopy thành công kỹ thuật không tạo quyền tải. Không đề xuất bypass.
- MediaStore/Room có thể lệch nếu user xóa file bên ngoài.
- Emulator không đại diện Bluetooth/headset/reboot/low-memory kill/device OEM.
- Wrapped/recommendations là local heuristic; metadata/artwork có thể thiếu.
- Demo APK ~52.21MiB do Python dependencies, Standard ~12.03MiB; APK metrics từ TASK10, không benchmark runtime RAM trong TASK11.
