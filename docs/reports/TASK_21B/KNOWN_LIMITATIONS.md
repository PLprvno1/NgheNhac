# Giới hạn đã biết

- Mục tiêu là 12–20 bài mỗi chủ đề. Mỗi lượt dùng tối đa hai truy vấn Tavily cùng chủ đề. Nếu kết quả còn ít sau khi lọc set, URL không hợp lệ và bài trùng, màn hình hiển thị số thực tế. Lần thử Chill có 11 bài sau hai truy vấn; toàn bộ 11 bài có artwork. Một bản mix dài có permalink của một track vẫn là một track hợp lệ.
- Mức độ phù hợp dựa trên truy vấn và thứ tự relevance của kết quả tìm kiếm. Kết quả có thể thay đổi khi hết cache hoặc làm mới. Bốn chủ đề ngoài Nhạc Việt và Chill chỉ được mở khi thiết bị mất mạng trong đợt kiểm thử ngắn.
- Artwork và thời lượng phụ thuộc metadata công khai; trước khi phát có thể hiện “Chưa có thời lượng”. Tính khả dụng của stream, preview và vùng phát do luồng playback hiện tại xác định.
- Thời hạn 24 giờ được kiểm ở ranh giới thời gian bằng unit test. Không chờ 24 giờ thực hoặc tiêu credit để tạo lỗi quota.
