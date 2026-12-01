# Thay đổi TASK 09C

- Thêm youtube_resolver.py: YoutubeIE embedded, canonical input/identity, bounded metadata transport, dependency diagnostics, chọn direct audio; không mapping hoặc download Python.
- Thêm EmbeddedPythonBridge.youtubeResolve và worker/deadline handoff trong PythonMediaResolver.
- Thêm YouTubeDirectDescriptor: kiểm identity/generation, first-party locator/expiry/redirect/header.
- DownloadSourceResolver nhận descriptor động và headers trong RAM.
- OnlineDownloadAction lấy video hiện tại qua verifier có sẵn, gọi resolver trực tiếp trong debug opt-in; dùng confirmation UI cũ; không fallback mapping.
- AudioDownloadClient hỗ trợ locator first-party theo phạm vi riêng, giữ validator cho direct file thường.
- DownloadRepository dùng source/header đã đăng ký và attribution không có signed URL; giữ service, conversion, MediaStore, Room schema.
- app/build.gradle.kts thêm YOUTUBE_DIRECT_RESOLVER_ENABLED: cần Python module và -PyoutubeDirectResolver=true; release luôn false.
- Thêm ba unit test và instrumentation diagnostic/end-to-end có argument opt-in.

338 file đã có trong baseline giữ nguyên hash; danh sách thay đổi tại logs/source-comparison.json. Baseline được chụp sau khi tạo prototype youtube_resolver.py; file này vẫn là module mới của TASK09C, không phải source TASK09A.

Windows tool app.py, encoder/LAME, native playback/service, UI XML, Room schema, Home/Search và SoundCloud không đổi trong TASK09C. Working tree đã có nhiều thay đổi từ các task trước; không suy danh sách thay đổi TASK09C từ git status toàn bộ.
