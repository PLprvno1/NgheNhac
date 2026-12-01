# Giới hạn TASK 09D

1. Chưa tạo file MP3 SoundCloud mới: full acceptance BLOCKED. Dependency build/import, metadata HTTP200 hoặc instrumentation OK không được tính là thành công tải.
2. Chỉ hỗ trợ original download mà uploader bật và server cho truy cập. Không hỗ trợ tải từ streaming-only, HLS, preview, encrypted media, private track, paid/geo/login restriction.
3. Hiraeth có CC-BY nhưng SoundCloud tắt download; The Following bật download nhưng original endpoint401. Không tự suy CC-BY cho phép vượt cơ chế truy cập của nền tảng.
4. Chưa có OAuth được SoundCloud cấp cho app/tài khoản; không thu cookie/token thủ công, không dùng credential bên khác hoặc retry client sau401/403.
5. Handoff original→MP3/192/MediaStore/offline đã viết nhưng chưa live-verified với SoundCloud; format/header/CDN redirect khác có thể cần điều chỉnh trong phạm vi dịch vụ cho phép. Validator redirect hiện giữ raw object path, nên không hỗ trợ redirect đổi path.
6. Không có automatic resume sau process death bằng signed URL; cần resolve lại. Deadline bỏ callback trễ, không kill CPython đang chạy. Worker/queue chung có giới hạn.
7. Chống trùng dựa canonical permalink/sourceKey và existing repository guard; chưa kiểm duplicate bằng một file SC live. Không nhận mapping/file cũ làm output mới.
8. Chỉ runtime-test x86_64 Android37. arm64/device/minSDK24 chưa chạy; có hai ABI theo cấu hình cũ.
9. Online Widget vẫn theo lifecycle/policy cũ; offline/background chỉ dành native local sau khi có file. Hồi quy local dùng file09C, không chứng minh SC offline mới.
10. Python là debug opt-in, các resolver trực tiếp có flag riêng; build thường không tự đóng gói Python. Không xuất release.
11. DNS public check không phải IP pinning hoặc audit mạng đầy đủ. Public JS client identifier không được lưu/log nhưng extractor vẫn phụ thuộc cấu trúc web SoundCloud.
12. Năm lint warnings có sẵn vẫn còn; không nâng dependency hoặc chỉnh UI ngoài phạm vi để xóa số lượng này.
