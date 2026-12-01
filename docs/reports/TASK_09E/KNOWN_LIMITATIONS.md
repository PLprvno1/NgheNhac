# Giới hạn còn lại

1. SoundCloud → MP3 vẫn BLOCKED bởi original HTTP401; chưa có phương thức xác thực/scope phù hợp được cấp cho app trong ngân sách0. Không có MP3 SoundCloud mới.
2. YouTube chỉ xác nhận hai video CC0 đã thử; không khẳng định mọi video/mạng đều tải được. Không có JS solver, cookie/account token, PO-token hoặc DRM bypass.
3. Dedup nội dung so byte file đã tải được quản lý; không nhận diện cùng bản nhạc với encoding/tag khác, không quét acoustic fingerprint mọi file thiết bị.
4. Khác input nhưng cùng file có thể có nhiều journal references; library chỉ một item. Chỉ khi người dùng xóa file mới gỡ các references của file đó.
5. Retry tải lại từ đầu, không HTTP Range/resume; source cần login/preview/HLS/challenge không được nâng quyền khi retry.
6. Deadline bỏ kết quả trễ/skip request hết hạn trong queue; CPython đang chạy không bị kill. Không hứa resolve tiếp tục khi app mất foreground hoặc hệ điều hành kết thúc process.
7. Chỉ giữ JPEG/PNG nhúng ≤2MiB khi chuyển đổi; không tự tải thumbnail web hoặc gán giấy phép ảnh từ giấy phép audio. Retriever có thể cấp phát ảnh trước khi kiểm size; không tuyên bố audit bộ nhớ đầy đủ.
8. Runtime nghiệm thu Pixel_4 x86_64/API37. Hai ABI giữ theo cấu hình cũ; arm64, điện thoại thật và minSdk24 chưa chạy. Android trước29 vẫn dùng đường app-specific Music cũ, không hứa public MediaStore như API37.
9. PSS chỉ mẫu nhẹ, không đo peak/performance diện rộng. Các phép nghe xác nhận bằng file/codec/player position; không đối chiếu cảm nhận loa vật lý.
10. Năm lint warnings có sẵn vẫn còn. Không nâng/suppress hàng loạt dependency để đổi số liệu.
11. Dữ liệu snapshot được cập nhật bởi các lượt phát kiểm thử bình thường; không reset. Shared source/locator nằm RAM, locator không được lưu cho resume.
12. Cần dùng đúng APK/path của profile; old app/build không phải đầu ra cuối09E. Không dùng test APK khác profile với app.
