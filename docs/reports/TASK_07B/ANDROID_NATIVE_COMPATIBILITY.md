# Android native, ABI và build

LAME 4.0 và JNI build bằng Android NDK r28c với target Android API 24. APK Java/XML dùng minSdk 24 và targetSdk 37. Mỗi ABI có `libmp3lame.so` và `libnghenhac_encoder.so`. ELF ghi AArch64 hoặc x86-64 đúng ABI. Mọi PT_LOAD dùng p_align 0x4000, và APK qua zipalign -c -P 16. Kiểm tra này xác minh cấu trúc binary/packaging. [Android 16 KB page sizes](https://developer.android.com/guide/practices/page-sizes)

- **PASS** · Chạy encoder Android trên Pixel_4 API 37 x86_64.
- **PASS** · Build, đóng gói và kiểm tra ELF cho arm64-v8a.
- **NOT_TESTED** · Điện thoại thật, runtime arm64-v8a và runtime trên thiết bị cấu hình trang 16 KB.

APK dùng hai thư viện biên dịch sẵn. Công cụ Python trong thư mục tools chỉ phục vụ build lại JNI/LAME. Runtime không có Python, PC bridge, adb reverse hay FFmpeg Windows.

