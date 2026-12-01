# SoundCloud – đối chiếu cuối TASK 09E

## Khác biệt với Windows
Đã đọc lại download_audio trong Tai_am_thanh_Windows/app.py. Tool dùng YoutubeDL với bestaudio/best và FFmpegExtractAudio192. Trong yt-dlp2026.11.23, SoundcloudIE thử original download khi uploader bật tải; nếu original401, upstream có thể cảnh báo rồi tiếp tục chọn transcoding/stream. Vì vậy “tool Windows nhận audio” không chứng minh file original được tải không đăng nhập.

Android hiện dùng cùng yt-dlp nhưng giới hạn formats=download, public single-track, downloadable=true, has_downloads_left=true và không fallback sang progressive/HLS khi original bị từ chối. Không thiếu FFmpeg/Deno cho việc resolve SoundCloud; Android đã có MediaCodec/LAME thay phần chuyển đổi Windows. Khác biệt chính nằm ở lựa chọn nguồn và điều kiện truy cập.

## Kiểm chứng TASK09E
Permalink tự động từ Widget: https://soundcloud.com/the80m/the-following.
Metadata Android trả ID343609555, public/ALLOW, downloadable=true, has_downloads_left=true; original endpoint trả HTTP401. Runtime Python3.13.16/yt-dlp2026.11.23 chạy được. Không có descriptor media được phép lấy ở lượt này, không tạo MP3 SoundCloud mới.

Hiraeth/CC-BY đã được TASK09D xác nhận download-disabled; không lặp lại phép thử đó ở09E. Không dùng website tác giả, FMA, Wikimedia, CCC hoặc file cũ để thay kết quả.

## Phương thức chính thức
[API Guide chính thức](https://developers.soundcloud.com/docs/api/guide) yêu cầu ứng dụng đăng ký và mô tả các flow xác thực. [Trang cấp credentials](https://developers.soundcloud.com/docs/api/register-app) hiện yêu cầu Artist Pro cho tự đăng ký. [SoundCloud Help về API](https://help.soundcloud.com/hc/en-us/articles/115003446727-SoundCloud-Public-APIs) còn nêu giới hạn với ứng dụng tải/lưu nội dung; có credentials không tự bảo đảm mọi use case được chấp thuận.

Project chưa có cấu hình app credentials/scope tải được SoundCloud cấp. Public client identifier mà web extractor đọc không phải credentials được cấp cho NgheNhac. Không chạy CLI đăng ký, mua gói, yêu cầu cookie/token thủ công hoặc tạo flow xác thực giả. Chưa xác định được phương thức chính thức phù hợp với cấu hình hiện có và ngân sách0.

## Kết luận
**BLOCKED SoundCloud → MP3.** Điều kiện tiếp tục thực sự là nguồn có bật tải và phương thức truy cập original được SoundCloud cấp quyền cho ứng dụng/tài khoản phù hợp. Không suy quyền đó từ mục đích học tập hoặc giấy phép bản ghi.

Widget nghe online, playlist/current-track identity vẫn hoạt động. Giao diện hiển thị lý do cần xác thực hoặc chưa bật tải bằng tiếng Việt. Source JSON và ảnh trong logs/soundcloud-result.json, screenshots/soundcloud-blocked.png.
