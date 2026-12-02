# Kiến trúc tìm kiếm

`SearchFragment` giữ nguồn, trường nhập, lịch sử, bộ lọc, loading, lỗi và Retry của Design System. UI chỉ gửi truy vấn khi nhấn nút, IME, lịch sử hoặc chủ đề. Sửa truy vấn hoặc đổi nguồn xóa kết quả thuộc yêu cầu cũ. ViewModel hủy tác vụ hẹn giờ hoặc CancellationSignal và dùng chính signal làm định danh khi nhận callback. Lần gửi online có debounce 220 ms. Chuẩn hóa NFC và khoảng trắng trước khi tạo truy vấn.

`SearchViewModel` giữ kết quả và token hiện tại qua điều hướng khi còn cùng source/query. Tải thêm hợp nhất theo TrackKey, YouTube ID hoặc permalink SoundCloud, giữ thứ tự từ provider. Token lặp bị chặn. Trang đang có vẫn hiển thị khi tải thêm lỗi. Làm mới truy vấn tải lại trang đầu qua provider và giữ kết quả cũ nếu làm mới thất bại.

YouTube giữ tham số loại video/kênh/playlist, thứ tự và thời lượng. Mỗi trang dùng `nextPageToken` từ API. SoundCloud dùng đúng tập kết quả Tavily đã tải, chia tối đa 8 mục mỗi lần hiển thị. Local ưu tiên tựa trùng, tiền tố tựa, cụm trong tựa, cụm nghệ sĩ/album, rồi các từ rải qua các trường. Người dùng vẫn chọn được Tên, Nghệ sĩ hoặc Thời lượng. Chỉ mặc định Liên quan khi có truy vấn; tìm rỗng hiển thị theo tên.

[Chiến lược cache](CACHE_AND_QUOTA_STRATEGY.md) · [Kiểm thử](TEST_RESULTS.md)
