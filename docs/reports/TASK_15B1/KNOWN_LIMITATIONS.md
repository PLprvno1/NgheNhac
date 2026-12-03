# Giới hạn

- Hai permalink khác nhau có thể trỏ tới cùng bài sau khi nghệ sĩ đổi slug. Ứng dụng giữ riêng vì hiện chưa có kho ánh xạ alias đã xác minh hoặc đồng bộ ID giữa các profile.
- Search có thể thiếu duration. Thời lượng xuất hiện khi native resolver hoặc trình phát có dữ liệu.
- Snapshot local cũ thiếu `downloadOrigin` vẫn mở được file. Liên kết nguồn xuất hiện ở snapshot mới sau khi mở lại bài từ bản tải.
- Standard giữ đường SoundCloud Widget hiện có. Native AAC HLS được kiểm chứng trên Demo.
- Phần hồi quy chỉ chạy các ca liên quan thuộc TASK 15 và 15A. Bộ legacy đầy đủ nằm ngoài phạm vi.
