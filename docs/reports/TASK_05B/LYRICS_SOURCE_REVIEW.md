# Nguồn Lyrics

| Nguồn | Kết quả |
| --- | --- |
| LRC, TXT của người dùng | Hỗ trợ nhập qua Android Storage Access Framework. Hoạt động offline |
| Dán hoặc nhập văn bản | Hỗ trợ, lưu ở chế độ TXT |
| Metadata nhúng | Luồng metadata hiện có cung cấp thông tin bài và ảnh bìa. Đọc thẻ lyrics riêng nằm ngoài bản này |
| LRCLIB | BLOCKED cho tích hợp. Tài liệu API cho thấy truy cập công khai, miễn phí, có giới hạn tốc độ, có lời thường và timestamp. Chưa xác minh quyền hiển thị/lưu lời cho các bài cụ thể hoặc độ khớp ở quy mô danh mục |
| SoundCloud | NOT_SUPPORTED. Widget có sự kiện vị trí và mục hiện tại, nhưng phải xác minh phiên bản bài, phạm vi preview và đồng bộ đúng mục playlist trước khi dùng; player vẫn hiển thị foreground |
| YouTube | NOT_SUPPORTED. Giữ IFrame và luồng MV |

Khảo sát LRCLIB dùng hai truy vấn beta v2 chỉ lấy metadata. **Nơi Này Có Anh** có nhiều bản ghi khoảng 260 giây và **EMBIETMA** có bản ghi 188 giây, đều báo có lời đồng bộ. Hai mẫu chứng minh có kết quả cho nhạc Việt và cho thấy có thể gặp trùng bản ghi. Chưa đo độ phủ hoặc độ khớp lời theo bản phối và chưa tải văn bản lời từ API. Tra cứu theo nghệ sĩ, tên, album và thời lượng tăng khả năng chọn đúng bản; mục tra theo chữ ký của tài liệu nêu sai số thời lượng khoảng ±2 giây khi có thời lượng. Điều kiện cần trước khi tích hợp là xác minh quyền sử dụng nội dung ở phạm vi dự kiến và đo trên các bản nhạc tiếng Việt đã biết chính xác phiên bản. [Tài liệu LRCLIB](https://lrclib.net/docs) · [SoundCloud Widget API](https://developers.soundcloud.com/docs/api/html5-widget)
