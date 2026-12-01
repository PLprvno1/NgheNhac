# Kiến trúc Android độc lập

`SearchFragment → SearchViewModel → SoundCloudSearchClient → Tavily HTTPS → RecyclerView → SoundCloud oEmbed → Widget`

- Java gọi `GET /usage` và `POST /search` trên `api.tavily.com`. Client chạy ngoài main thread, đặt timeout, giới hạn dữ liệu đọc và tắt tự chuyển HTTP redirect. Nút Tìm kiếm, IME Search và Thử lại là các thao tác gửi truy vấn. Phản hồi đã lỗi thời bị bỏ qua.
- Tham số Search giữ như TASK 04H. `basic`, `auto_parameters=false`, domain `soundcloud.com` theo chế độ `restrict`, tối đa 20 kết quả, yêu cầu usage cùng kết quả và tắt answer/raw content. [Tavily Search](https://docs.tavily.com/documentation/api-reference/endpoint/search)
- Permalink qua bộ kiểm tra dùng chung với Discovery và Share. Kết quả loại hồ sơ, trang điều hướng, URL riêng tư và trùng permalink. Xếp hạng giữ thứ tự ưu tiên tên chính xác, độ phủ từ khóa bỏ dấu, cụm tên và uploader, track rồi score.
- Cache LRU giữ tối đa 48 truy vấn trong bộ nhớ trong 10 phút. Ba kết quả đầu được bổ sung oEmbed nếu cần. Player cũ tiếp tục xác nhận nội dung và phát.
- Bộ kiểm tra quota yêu cầu gói miễn phí, không có hạn mức trả phí và còn credit. Mức sử dụng làm mới sau hai phút. Android trừ credit dự kiến trước POST và điều chỉnh khi Tavily trả usage. Bộ đếm phiên giữ mức thận trọng nếu Usage API báo chậm. [Tavily Usage](https://docs.tavily.com/documentation/api-reference/endpoint/usage)
- Khóa được Gradle đọc từ `tavily.local.properties` và đưa vào BuildConfig debug. BuildConfig release dùng chuỗi rỗng. Cấu hình loopback 8765 vẫn phục vụ fixture cũ.
