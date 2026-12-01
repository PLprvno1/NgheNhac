# Sử dụng và tái tạo

Không cần bổ sung cookie, token, API key hoặc backend để dùng đúng ca đã nghiệm thu. Debug opt-in đã cài trên Pixel_4/user0; bài mới có hậu tố [7ebcadc4] trong Nhạc đã tải.

1. Mở video YouTube mà bạn có quyền lưu bản ghi.
2. Nhấn Tải MP3; app lấy URL hiện tại, không cần dán.
3. Nếu có descriptor được chấp nhận, sheet cũ hiện M4A → MP3/CBR192; xác nhận Tải xuống.
4. Theo dõi Download Manager, sau COMPLETED mở Nhạc đã tải.
5. Nếu nguồn yêu cầu xác thực/challenge hoặc HTTP403, dừng tại lỗi; không dùng file mapping cũ để tính thành công.

## Build lại đúng chế độ
Dùng JDK17/Android SDK hiện có và build Python path cục bộ đã cấu hình từ TASK09A:
```powershell
.\gradlew.bat --offline -PpythonResolver=true -PyoutubeDirectResolver=true -PresolverBuildPython=C:/Users/holon/AppData/Local/NgheNhacBuild/task09a/python313/tools/python.exe :app:assembleDebug
```
Không bật flag youtubeDirectResolver thì luồng mới không được chọn. Không thay Google Cloud hoặc khóa cục bộ.

## Lặp lại instrumentation
Ca directUrlProducesNewMp3OnAndroid yêu cầu chưa có direct download cùng video, để không thể PASS bằng file cache. Hiện đã có output mới nên chạy lại nguyên ca sẽ dừng ở precondition. Đây là chủ đích bảo vệ nghiệm thu, không phải lỗi extractor. Nếu cần làm lại, xóa đúng bản direct [7ebcadc4] qua app sau khi tự quyết định, không xóa dữ liệu ứng dụng hoặc bản tải cũ.

Không có yêu cầu bắt buộc nào còn thiếu để hoàn thành ca này. Trước khi dùng video khác, cần tự xác định quyền với nội dung tương ứng; kết quả kỹ thuật không thay việc ấy.
