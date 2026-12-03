# Việc người dùng cần quyết định hoặc thực hiện – TASK 15

## 1. Xác nhận phạm vi dùng phương án C (quan trọng)
Native SoundCloud trong Demo dùng yt-dlp đọc `client_id` công khai từ JavaScript của soundcloud.com. Hệ thống chỉ phát track public mà SoundCloud cho phép nghe đầy đủ (`policy=ALLOW/MONETIZE`), và không dùng tài khoản, cookie, OAuth, DRM hay preview. Đây **không** phải credentials SoundCloud cấp cho NgheNhac, và Điều khoản API hạn chế ứng dụng streaming tổng hợp.

- Nếu chỉ dùng cho đồ án phi thương mại trên lớp: giữ mặc định của Demo.
- Nếu muốn tắt: build với `-PsoundcloudNativeStream=false`. SoundCloud sẽ quay về Widget foreground như TASK 14.
- Không phân phối bản Demo này ra công chúng.

## 2. Đường hợp chuẩn cho bản phân phối (phương án A + E)
1. Đăng ký app tại https://developers.soundcloud.com/docs/api/register-app. Việc này cần gói Artist Pro; task không tự mua.
2. Đặt `client_secret` trên một backend nhỏ do nhóm quản lý, **không** đưa vào APK. Backend xin token `client_credentials` (HTTP Basic), cache token đến gần hạn, tuân giới hạn 50 token mỗi 12 giờ.
3. Backend chỉ trả cho app `hls_aac_160_url` (dự phòng `hls_aac_96_url`) của `/tracks/{urn}/streams` kèm `expires`. App chỉ cần thay `Transport` của `SoundCloudStream`; ResolvingDataSource, phục hồi và snapshot giữ nguyên.
4. Hiển thị ghi nguồn SoundCloud và link về track theo Terms of Use.

## 3. Kiểm thử trên thiết bị thật (chưa thể làm trên AVD)
Tai nghe có dây (rút tai nghe để kiểm tra pause khi audio becoming noisy), nút media Bluetooth, khóa màn hình trên điện thoại thật, và tiết kiệm pin của hãng (Doze/App standby).

## 4. Tavily
Laptop hiện đã có `tavily.local.properties` hợp lệ, và live SoundCloud Search (blocker của TASK 14) đã chạy được trong TASK 15. Không cần thao tác thêm.
