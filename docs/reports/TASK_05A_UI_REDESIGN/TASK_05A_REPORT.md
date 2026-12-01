# TASK 05A · Thiết kế lại NgheNhac

NgheNhac dùng giao diện tối mặc định với nền than, điểm nhấn xanh lá và artwork ở trung tâm. Giao diện triển khai ngay trên app Java, XML và Material hiện có. Bản debug đã được cài và chạy trên Pixel_4.

- **Home và Search** có spotlight, đường tắt khám phá, shelf ngang, bộ chọn nguồn và danh sách kết quả native gọn hơn. Tìm kiếm có skeleton khi tải và thông báo lỗi hoặc danh sách trống ngay trong màn hình.
- **Các màn phát** dùng chung bảng màu và phân cấp. Full Player cục bộ có artwork lớn, seek và nút Phát nổi bật. Mini Player nằm trên thanh điều hướng. SoundCloud Widget và YouTube IFrame giữ điều khiển gốc trong khung mới.
- **Thư viện và Yêu thích** ưu tiên số lượng bài, nội dung đã lưu, playlist và bài nghe gần nhất. Nút tim của Full Player đồng bộ với danh sách Yêu thích cục bộ.
- **Các nút mở ngoài** được gỡ khỏi bề mặt phát chính do NgheNhac vẽ. Menu debug giữ lối mở liên kết khi cần kiểm tra. Các thành phần do nhà cung cấp vẽ trong nội dung nhúng vẫn hiện theo dịch vụ.

Giữ các nguồn tìm kiếm và phát đã có, dịch vụ Media3 và schema Room. Chế độ giao diện đã lưu vẫn được áp dụng. Xem [kết quả kiểm thử](TEST_RESULTS.md), [quy cách thiết kế](DESIGN_SYSTEM.md) và [ảnh trên máy ảo](screenshots/).
