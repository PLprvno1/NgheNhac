# Giới hạn đã biết – TASK 15

1. **Phụ thuộc API nội bộ của SoundCloud (api-v2) và `client_id` công khai lấy từ web.** Nếu SoundCloud đổi cách trang web nhúng client id hoặc đổi transcodings, resolver sẽ trả lỗi tạm thời hoặc `NO_FULL_AAC_HLS`. Khi đó app dùng dialog để người dùng tự chọn Widget foreground. Đây không phải credentials được cấp cho NgheNhac, xem SOUNDCLOUD_RESEARCH.
2. **Chỉ có trong Demo debug.** Standard và release luôn dùng Widget foreground như trước, vì không có Python resolver.
3. **Độ trễ lần đầu.** Lần resolve đầu tiên sau khi mở app mất khoảng 9 s trên Pixel_4, gồm khởi động CPython và tải ~2,9 MB JS để đọc client id. Các lần sau dùng client id trong RAM, mất khoảng 3–5 s. Mỗi bài trong queue được resolve khi ExoPlayer chuẩn bị bài đó (trước khi bài hiện tại kết thúc).
4. **Không ngắt được CPython.** Timeout 40 s chỉ trả lỗi cho người gọi; worker Python vẫn chạy đến khi request 12 s hết hạn. Các resolve được xử lý tuần tự trên một worker.
5. **Playlist/set, private link, track SNIP hoặc BLOCK** không phát native. SNIP và BLOCK được bỏ qua trong queue kèm thông báo. Playlist/set vẫn mở bằng Widget.
6. **Lịch sử nghe, Favorites, Lyrics, Visualizer và thông tin track** vẫn chỉ hỗ trợ LOCAL `TrackKey`. Bài SoundCloud native không được ghi vào lịch sử nghe, vì `MusicSource` hiện chỉ có YOUTUBE/LOCAL. Thêm nguồn mới vào Room nằm ngoài phạm vi task.
7. **Ghi nguồn.** Item có album "SoundCloud", hiển thị uploader và artwork, nhưng Full Player native chưa có nút "Mở trên SoundCloud". Điều khoản API yêu cầu link về track; nếu phân phối rộng hơn cần bổ sung.
8. **Hết hạn ~2 giờ.** Pause lâu hơn hạn của URL sẽ khiến CDN trả 403 khi phát tiếp. App xử lý bằng một lần resolve lại và prepare lại tại vị trí cũ (đã kiểm thử bằng 403 controlled). Ca hết hạn tự nhiên sau 2 giờ chưa được chạy thực tế (NOT_TESTED live).
9. **Chỉ chạy trên emulator.** Chưa có PASS cho Bluetooth, tai nghe vật lý hoặc thiết bị thật. Audio becoming noisy dùng cơ chế sẵn có của Media3 (`setHandleAudioBecomingNoisy(true)`) nhưng chưa thể kích hoạt trên AVD (NOT_TESTED).
10. **Queue từ Search** chỉ gồm các track đơn đang hiển thị trên trang kết quả. Bấm "Tải thêm" sau khi đã phát sẽ không tự thêm bài vào queue đang chạy.
