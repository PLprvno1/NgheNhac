# Kiến trúc tìm kiếm

```text
SearchFragment → SearchViewModel → SoundCloudSearchClient
    → http://127.0.0.1:8766 qua ADB reverse → Python bridge
    → HTTPS Tavily Search → xếp hạng và chuẩn hóa permalink
    → RecyclerView → oEmbed → SoundCloud Widget hiện có
```

Bridge chấp nhận JSON tối đa 2 KiB, từ khóa tối đa 160 ký tự và tối đa 20 mục. URL phải dùng HTTPS, host SoundCloud được phép và đường dẫn track hoặc playlist. Bridge loại profile, trang hệ thống, liên kết riêng tư và trùng permalink. Android xác thực lại trước khi hiển thị hay điều hướng.

Thứ tự ưu tiên tên khớp chính xác, độ phủ từ khóa không dấu, cụm tên hoặc uploader, loại track và score Tavily. Nhãn phiên bản dựa vào từ xuất hiện trong tiêu đề. Uploader có thể là người đăng bản remix hoặc cover.

ViewModel dùng worker riêng, nhận kết quả trên main và bỏ phản hồi cũ sau khi người dùng sửa từ khóa hoặc đổi nguồn. Kết quả đã nhận giữ trong ViewModel khi quay lại danh sách, đổi tab hoặc xoay Activity. Chỉ nút tìm, IME Search hoặc Thử lại gửi request. Cache bridge giữ tối đa 48 truy vấn trong 10 phút.

Ba mục đầu được bổ sung metadata oEmbed sau khi danh sách đã hiện. Ảnh được nhận từ miền CDN đã kiểm tra. Mục còn lại dùng placeholder và được oEmbed xác minh khi chọn. Sources YouTube, nhạc thiết bị, Room, queue và điều phối playback dùng luồng sẵn có.
