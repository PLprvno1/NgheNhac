# Kết quả kiểm thử

28/11/2026 · Pixel_4 API 37 · bản debug cài cập nhật bằng ADB.

| Ca kiểm thử | Trạng thái | Kết quả |
| --- | --- | --- |
| Tavily thật và 10 truy vấn | PASS | Smoke HTTP 200 và một credit. Bộ 10 truy vấn PC có thống kê, permalink và top 5 riêng |
| Nhập và tìm trong app | PASS | 16 kết quả cho Noi Nay Co Anh, 15 cho HIEUTHUHAI và 19 cho Alan Walker Faded trong lượt kiểm thử chính |
| Metadata và artwork | PASS | Uploader và artwork oEmbed xuất hiện ở các thẻ đầu. Nội dung thiếu ảnh dùng placeholder |
| Chọn kết quả và playback | PASS | Ba permalink ngoài 32 mục mở Widget trực tiếp, có READY, PLAY và vị trí tăng |
| Pause, Resume, Seek | PASS | Mẫu LBASS tạm dừng ở 4.687 ms, phát tiếp rồi tua gần cuối. Phân loại dưới đây dựa vào FINISH |
| Back và đổi nguồn | PASS | Back giữ kết quả SoundCloud. Tìm kiếm YouTube trả Faded, nhạc cục bộ trả bản tone trong thư viện |
| Mất bridge | PASS | Tháo ADB reverse làm hiện thông báo và nút Thử lại. Khôi phục cổng 8766 sau phép thử |
| Discovery và Dark/Light | PASS | Discovery vẫn có 32 mục. Đổi theme giữ 19 kết quả SoundCloud trong ViewModel |
| Share, YouTube IFrame và điều phối | PASS | 3 instrumentation smoke test dùng luồng TASK 04G trên build TASK 04H |
| Room, Media3 và Playback Snapshot | PASS | Chuyển nguồn từ local đang phát qua Share giữ media ID, queue snapshot, phiên bản và số dòng các bảng Room. Local phát lại theo thao tác |
| Debug build, test, lint | PASS | 12 Android unit test, 5 Python unit test, lint 0 lỗi và 13 cảnh báo |
| Quota thật đã cạn và key bị thu hồi | NOT_TESTED | Đường quota kiểm tra bằng unit test. Tài khoản demo còn credit và khóa đang hợp lệ |
| Preview trên kết quả mới | NOT_TESTED | Ba mẫu mới đều kết thúc gần thời lượng công bố. Màn player tiếp tục xử lý preview theo TASK 04G |

## Ba bài mới đã nghe

Full track ở đây xác nhận đầu bài và đoạn cuối bản đăng bằng seek và FINISH. Tên nghệ sĩ trong tiêu đề chưa chứng minh nguồn đăng chính thức.

| Kết quả | PLAY_PROGRESS | FINISH / thời lượng công bố | Phân loại |
| --- | ---: | ---: | --- |
| [Nơi Này Có Anh · LBASS Espresso Edit](https://soundcloud.com/djlbass/son-tung-mtp-noi-nay-co-anh) | 3.489 ms | 194.037 / 194.038 ms | Full track |
| [EMBIETMA · HIEUTHUHAI x KNG](https://soundcloud.com/hieuthuhai/embietma) | 3.565 ms | 188.046 / 188.072 ms | Full track |
| [Alan Walker – Faded · R3Z Music](https://soundcloud.com/r3z-musicc/alan-walker-faded) | 3.467 ms | 210.239 / 210.330 ms | Full track |

## Ảnh Pixel_4

1. [Nguồn SoundCloud](screenshots/01-search-source.png)
2. [Nơi Này Có Anh](screenshots/02-noi-nay-co-anh.png)
3. [HIEUTHUHAI](screenshots/03-hieuthuhai.png)
4. [Alan Walker Faded](screenshots/04-alan-walker-faded.png)
5. [Bài Faded ngoài danh mục](screenshots/05-new-track.png)
6. [Player đang phát từ kết quả](screenshots/06-playing.png)
7. [Quay lại giữ danh sách](screenshots/07-back-to-results.png)
8. [Lỗi khi mất bridge](screenshots/08-bridge-error.png)
