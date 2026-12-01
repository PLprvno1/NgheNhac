# ABI và native packaging
| Kiểm tra | Kết quả |
|---|---|
| Build x86_64/arm64-v8a |PASS; Python và LAME cùng được đóng gói |
| Runtime CPython/yt-dlp trên Pixel_4 x86_64 API37 |PASS |
| Native LAME binaries |PASS hash nguyên trạng cả hai ABI |
| Tên JNI |Không trùng entry ZIP; libcrypto/ssl_python và _chaquopy là các tên khác nhau |
| ELF PT_LOAD alignment |PASS138 ELF kể cả extensions trong assets .imy, tối thiểu16384 |
| zipalign -c -P16 4 |PASS normal và opt-in APK |
| Page size Emulator thực |4096 byte |
| Runtime ARM64/điện thoại thật/thiết bị trang16 KB |NOT_TESTED |

Đã kiểm ELF machine và load segments cho JNI x86-64/AArch64, kiểm thêm native extensions Python trích từ archive nội bộ. Không suy diễn build ARM thành runtime PASS hoặc zipalign thành kiểm thử thiết bị16 KB.

Chaquopy giới hạn dòng Python 3.13 ở64-bit; không thêm ABI32-bit. App minSdk24/target37 và native encoder cũ không hạ. [ABI Chaquopy](https://chaquo.com/chaquopy/doc/current/android.html#abiFilters)

Thông báo strip SDK libraries không thành lỗi build; không thay binary/flags LAME để che nó. Runtime không có FFmpeg/FFprobe/Deno Windows hay subprocess tool ngoài APK.
