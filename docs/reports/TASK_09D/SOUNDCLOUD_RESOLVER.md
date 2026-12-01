# SoundCloud Resolver

## Đầu vào và identity
OnlineDownloadAction lấy SOUNDCLOUD:permalink do Widget xác minh, không lấy URL playlist đã dùng để mở player. captureDownloadIdentity gọi getCurrentSound bất đồng bộ và dùng request/version để bỏ callback cũ. Java so permalink thực với selection hiện tại, rồi tạo SoundCloudDownloadRequest bất biến.

Chuyển bài qua native Next/Previous/Skip xóa currentTrackLink và download key ngay. Widget cũng phát TRACK_CHANGING khi chuyển/PLAY, tăng version để bỏ metadata/callback trước. Khi activity unmount hoặc đổi selection, kết quả resolver trễ không được mở sheet hoặc submit job.

[Widget API chính thức](https://developers.soundcloud.com/docs/api/html5-widget) xác định getCurrentSound/getCurrentSoundIndex là asynchronous getters; không đọc chúng như giá trị đồng bộ.

## Extractor
Module soundcloud_resolver.py dùng SoundcloudIE trong cùng YoutubeDL/Chaquopy runtime. Kế thừa parser và original download extraction của upstream, bổ sung:
- Chỉ public single-track, exact permalink/track ID, không private token/playlist/preview/blocked.
- downloadable=true và has_downloads_left=true trước khi gọi original endpoint.
- formats=download loại mọi progressive/HLS stream khỏi đường tải.
- Client identifier được extractor đọc từ public JavaScript của chính SoundCloud, chỉ trong RAM; không hardcode client ID, không account credential/cookie/OAuth.
- Không refresh identifier/thử lại sau401/403. Không gửi request login, không dùng tài khoản khác hoặc link tải bên ngoài.
- HTTPS allowlist SoundCloud metadata/assets và HEAD kiểm original sndcdn; DNS public, timeout12s/request, response tối đa8MiB, tối đa16 request và redirect hữu hạn.
- Không fetch cover art cho descriptor. Python không tải file hoặc chuyển đổi.

Descriptor chỉ original có format hỗ trợ, không DRM/fragment. Java kiểm generation, page, track ID, quyền, URL HTTPS *.sndcdn.com, và chỉ User-Agent header. Redirect media giữ cùng raw path; không sửa chữ ký. Không giải token/DRM/access challenge.

## Nguồn và quyền đã kiểm tra
[Hiraeth trên SoundCloud](https://soundcloud.com/scottbuckley/hiraeth-cc-by) và [trang tác giả](https://www.scottbuckley.com.au/library/hiraeth/) nêu CC-BY; metadata live của Android vẫn cho downloadable=false. Giấy phép bản ghi không làm cờ tải của SoundCloud tự đổi. Không tải MP3 ở website tác giả để thay kết quả.

The Following được chọn vì upstream có ca original-download và metadata live xác nhận uploader bật tải/còn lượt; license=all-rights-reserved, không suy ra quyền tái sử dụng thương mại. Request original thực tế401, nên dừng trước media.

[SoundCloud Help: Downloading tracks](https://help.soundcloud.com/hc/en-us/articles/115003448787-Downloading-tracks) mô tả tải file gốc khi đăng nhập và người đăng bật tải. Điều này phù hợp với401 quan sát được, nhưng không dùng tài liệu để khẳng định mọi URL/mọi ứng dụng đều sẽ có cùng kết quả.

Hai JSON trong logs/hiraeth-resolver-result.json và logs/following-resolver-result.json chứa runtime/status/permission/request status thật, không locator hoặc client identifier.
