# Sử dụng bản thử
Không cần gửi key/cookie/token, mua API credit hoặc đổi Google Cloud. Bản debug opt-in cuối được cài trên Pixel_4; mạng đã bật lại, phát nhạc pause.

## Mở thử
Settings → Developer Tools → URL Resolver Test.
- Kiểm tra runtime để xem version/hàm Python.
- Xác định nguồn CCC. Nếu file completed còn hợp lệ, ưu tiên dùng file đó, không chạy Python/download lặp.
- Khi chưa có output: descriptor hợp lệ mới bật Chuyển sang Download Manager.
- Nghe lại Lightningtalks trong Nhạc đã tải. File42.175.542 byte được giữ cho demo; không xóa file cũ.
- Hủy hoặc rời màn tool sẽ vô hiệu hóa kết quả resolver tới muộn.

## Build
Bản thường: .\gradlew.bat :app:assembleDebug
Bản thử: .\gradlew.bat -PpythonResolver=true -PresolverBuildPython=C:/path/to/python3.13.exe :app:assembleDebug
Cần Python 3.13 trên máy **build**, không cần trên thiết bị người dùng. Phiên bản micro build không phải phiên bản runtime Android. Dependency tải ở lần build đầu; không runtime updater.

Để vô hiệu hóa thử nghiệm, build/cài debug thường không có flag. Module/entry Python không vào bản thường; file đã tải vẫn phát được. Không đổi minSdk/toolchain.

## Nghiệm thu tiếp nếu có thiết bị
ARM64, trang16 KB và loa thật còn NOT_TESTED; chưa cần cung cấp điện thoại để hoàn tất báo cáo. Direct YouTube/SoundCloud không được mở bằng thao tác này, chỉ mapping độc lập hiện có.

Không commit/push, không release/AAB, không ZIP. Báo cáo chỉ ở docs/reports/TASK_09A. Dừng sau TASK09A.

Python build đã có cục bộ tại C:/Users/holon/AppData/Local/NgheNhacBuild/task09a/python313/tools/python.exe; có thể dùng đường dẫn này cho resolverBuildPython trên máy hiện tại. Không đưa đường dẫn đó vào mã Gradle để ràng buộc máy khác.
Queue/snapshot hiện chọn Lightningtalks do các lượt phát thử thực tế; format lưu/khôi phục và engine được giữ nguyên. Không xóa snapshot hoặc file nhạc cũ.
