# Thay đổi TASK09A
## Thêm
- Module pythonresolver (Chaquopy 17.2.0, Python 3.13, yt-dlp 2026.11.23).
- EmbeddedPythonBridge và Python module audio_resolver.
- Java ResolverRequest, ResolvedAudioSource, ResolverException, PythonMediaResolver.
- DownloadNetworkPolicy cho endpoint công khai.
- UrlResolverTestActivity debug/internal, resources riêng; entry chỉ hiện khi opt-in.
- Bốn unit boundary test; Resolver/Download/Mapping instrumentation có mục tiêu.

## Sửa nhỏ cần thiết
- settings.gradle.kts include module theo flag, app debug dependency/BuildConfig; release flag luôn false.
- DownloadSourceResolver đăng ký descriptor đã duyệt trong RAM.
- DownloadRepository lưu attribution CCC và guard source chưa đăng ký.
- AudioDownloadClient overload Source, DNS check và redirect CCC giữ identity/path.
- OnlineDownloadAction hiển thị trạng thái chuyển mã đúng.
- DeveloperToolsActivity thêm lối vào tool, không thêm tab/Home shortcut.

## Giữ nguyên
Home/Search/Main/IFrame/Widget/native playback/tracker/recommendation/statistics, DownloadFileStore/TransferService/AudioConverter, LAME và Room schema. Hash75file bảo vệ khớp baseline, gồm tool Windows. Dependency version catalog và API key không thay.

Lỗi plugin khai báo lặp, validation mirror, assertion JSON escape và navigation harness đã được ghi trong logs/test report. Không reset working tree, commit/push, release/AAB hoặc ZIP.
