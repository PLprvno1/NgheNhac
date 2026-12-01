# SoundCloud Discovery

Danh mục gồm 32 permalink, với 15 bài và 17 playlist. Tất cả có phản hồi oEmbed HTTP 200 và iframe SoundCloud. Danh sách mang tính tuyển chọn cho đồ án. Từng card ghi uploader và mở đúng permalink của tác phẩm hoặc playlist. [oEmbed chính thức](https://developers.soundcloud.com/docs/oembed)

Tám bài kế thừa bằng chứng nghe trọn từ [TASK 04F](../TASK_04F/MUSIC_CATALOG_TEST.md). Một bài có preview được xác nhận. Các bản mới chỉ xác minh permalink, metadata và mã nhúng, nên mặc định chưa xác định thời lượng phát thực. OEmbed 200 có thể tồn tại cùng giới hạn phát.

| Nhóm lọc | Số mục |
| --- | ---: |
| Nhạc Việt | 7 |
| Quốc tế | 3 |
| EDM | 10 |
| Remix | 3 |
| Lo-fi | 7 |
| Chill | 8 |
| Indie | 5 |
| Playlist | 17 |

Một mục có thể thuộc nhiều nhóm. Dữ liệu danh mục chỉ chứa permalink, tên công khai, uploader, nhãn nhóm và kết quả kiểm tra đã có. Không có stream URL, ảnh cache hoặc yêu cầu mạng khi gõ từ khóa.

Tìm kiếm trong danh mục chuẩn hóa Unicode và chữ đ, khớp từ theo tên, uploader và nhóm. Nút **Tìm trên SoundCloud** mở URL tìm kiếm chính thức, mang theo từ khóa qua tham số `q`. REST toàn danh mục ở trạng thái **BLOCKED** trong ngân sách hiện tại. [SoundCloud Search](https://help.soundcloud.com/hc/en-us/articles/115003568168-Search-on-SoundCloud) · [Đăng ký API](https://developers.soundcloud.com/docs/api/register-app)

Phần mở rộng dựa trên trang album hoặc playlist công khai và tên uploader do oEmbed trả về. [Project Life](https://soundcloud.com/project-life-88100663/sets/free-music) · [Lo-fi Hip Hop](https://soundcloud.com/metanoia-audio/sets/lo-fi-hip-hop) · [Nhạc Việt](https://soundcloud.com/ma-nhim/sets/hieuthuhai) · [Remix từ Monstercat Uncaged](https://soundcloud.com/monstercat-uncaged-1997/sets/darren-styles-us-against-the)
