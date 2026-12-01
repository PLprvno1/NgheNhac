# Dữ liệu và quyền riêng tư

Cá nhân hóa và Wrapped tính tại máy. Không analytics, login, cloud sync, backend, AI API hay quyền mới. Không gửi history/Favorite/profile đến Tavily, YouTube, SoundCloud. Các luồng discovery online hiện có hoạt động riêng.

Room giữ version 3, không migration/destructive migration. Chỉ thêm query đọc favoriteKeys(). Model dùng Events thay cho legacy recent; không chèn lịch sử để làm đẹp Wrapped.

Preferences personalization lưu cấu hình, exclusion, thứ tự Daily Mix và dấu hiệu tổng thời gian để bỏ cache khi history giảm. Được loại khỏi cloud backup và device-transfer cùng dữ liệu cá nhân hiện có. Không lưu bản sao event để phục hồi lịch sử đã xóa.

clearHistory() vẫn chỉ xóa Events/recent. Observer và refresh khi quay lại cập nhật gợi ý/Statistics/Wrapped; Favorite và playlist giữ nguyên. Thử xóa chỉ dùng Room in-memory, không xóa lịch sử thật.

PNG chỉ xuất nội dung người dùng đang preview; không đưa URI file, đường dẫn máy, cookie, API Key hay token vào renderer. FileProvider cấp quyền đọc tạm qua intent; cache prune khi lần chia sẻ sau gặp file >24h. Các card đã chủ động tạo có thể còn trong cache tới khi prune/Android dọn; không dùng card để tái tạo history.

Các bản sao DB phục vụ đối chiếu chỉ đặt ngoài report tại máy dev và được dọn sau khi kiểm tra. ZIP chỉ có Markdown, screenshot và log chọn lọc, không có DB/preferences, nhạc, key hay APK.
