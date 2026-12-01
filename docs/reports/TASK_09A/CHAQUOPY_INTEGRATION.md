# Tích hợp Chaquopy
Module mới pythonresolver chỉ được include khi -PpythonResolver=true. App dùng debugImplementation của module đó; build thường không resolve plugin Python, không có Python assets/JNI. Release không phụ thuộc module và flag resolver=false; không build release để thử.

| Thành phần | Phiên bản thực |
|---|---|
| Chaquopy plugin |17.2.0 |
| Runtime Python |3.13.16, cấu hình dòng3.13 |
| Build Python trên máy dev |3.13.9 portable, NuGet Python chính thức |
| yt-dlp |2026.11.23 |
| AGP/minSdk/Java/Media3 |9.3.3/24/17/1.11.1, giữ nguyên |

Python build đặt qua -PresolverBuildPython, không hardcode đường dẫn máy dev trong Gradle source. Portable Python nằm ngoài repo, không thêm vào PATH toàn hệ thống. Lần build đầu tải dependency; runtime không tải code/plugin.

EmbeddedPythonBridge.runtime kiểm Python.isStarted trong synchronized trước start(AndroidPlatform). Chỉ gọi từ worker resolver; MusicApplication.onCreate không khởi tạo Python. Constructor/manifest Application cũ được giữ. [Chaquopy setup](https://chaquo.com/chaquopy/doc/current/android.html), [ma trận hỗ trợ](https://chaquo.com/chaquopy/doc/current/versions.html)

## Lỗi và kết quả
Khai báo phiên bản com.android.library lần đầu bị “already on the classpath with an unknown version”. Đã bỏ phiên bản lặp, dùng AGP sẵn có; không downgrade. Build module, normal debug và opt-in debug đều PASS.

Compiler còn warning J2ObjC ReflectionSupport.Level không có annotation class và thông báo không strip một số thư viện SDK; build thành công, binary/alignment/runtime đã kiểm tra. Không thêm dependency chỉ để che warning.

## License
Chaquopy: MIT; từ12.0.1 upstream bỏ hạn chế license cũ. yt-dlp package: Unlicense; CPython: PSF License v2 cùng các notice thành phần tích hợp. LAME4.0/JNI cũ giữ nguyên LGPLv2-or-later và notice. Không xóa giấy phép trong gói upstream.
[Chaquopy licensing](https://chaquo.com/chaquopy/license/), [MIT notice](https://github.com/chaquo/chaquopy/blob/master/LICENSE.txt), [yt-dlp license](https://github.com/yt-dlp/yt-dlp/blob/master/LICENSE), [Python licenses](https://docs.python.org/3.13/license.html).
