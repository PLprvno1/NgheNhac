# Kiến trúc Widget

```text
URL công khai hoặc mẫu đã kiểm chứng
  -> SoundCloudLink chuẩn hóa URL
  -> SoundCloudEmbedClient lấy JSON oEmbed chính thức
  -> SoundCloudPlayerActivity gắn WebView hiển thị
  -> soundcloud-player.html gắn iframe và SC.Widget
  -> sự kiện và getter bất đồng bộ cập nhật UI Android
```

- PoC có lối vào riêng trong launcher của bản debug. Màn hình có nhập URL, mẫu, tìm kiếm qua Intent, Widget, thời gian, tua, điều khiển playlist và đường về Thư viện.
- Client kiểm tra HTTPS, host, cấu trúc URL và giới hạn kích thước phản hồi. Nó chỉ dùng thuộc tính `src` của iframe chính thức từ oEmbed. WebView tải HTML do app sở hữu, hạn chế điều hướng và tắt file/content access. Widget API dùng `postMessage` giữa trang chứa và iframe. Android đọc thông điệp trạng thái có prefix và JSON qua title của WebView đang hoạt động. Nội dung web không nhận JavaScript interface của Android.
- Getter Widget trả về bằng callback. Đợt đọc metadata cũ bị bỏ qua khi chuyển track. Kết quả oEmbed cũ bị bỏ qua khi người dùng đổi URL hoặc Activity bị hủy. Callback báo lỗi và thời gian chờ đưa màn hình về trạng thái có thể thử lại.
- Widget được hủy khi Activity mất trạng thái foreground. Quay lại tạo iframe mới với autoplay tắt. Giao diện chỉ giữ URL có thể tải lại.
- `NativePlayback` cấp quyền cho một player nhúng tại một thời điểm. Khi một phiên mới nhận quyền, cơ chế này dừng phiên nhúng trước và tạm dừng Media3. Lệnh native bị chặn trong lúc phiên nhúng đang giữ quyền. Queue, Room và Playback Snapshot tiếp tục dùng cơ chế của Media3 hiện có.
- Playlist SoundCloud nằm trong Widget. Danh sách chọn bài Android hiển thị tối đa 20 mục đầu, còn Widget tiếp tục quản lý toàn bộ playlist.
