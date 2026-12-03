# TASK 18B – Known Limitations

- **Số đo lấy từ emulator và APK debug.**
  - Class verification của ART chiếm khoảng 50% main thread lúc khởi động.
  - Codec trên emulator là software.
  - Không suy ra mức pin hay hiệu năng của máy thật. Bản release có R8 và baseline profile sẽ khác.
- **Chưa tối ưu:**
  - inflate Home;
  - `AudioPlaybackService.onCreate` (≈335 ms tạo ExoPlayer và MediaSession trên main thread; đây là việc bắt buộc, không tách thêm player hay service);
  - RAM khi phát (+≈40 MB: dex mmap của bản debug, native codec, buffer). Không thấy rò rỉ.
- **SoundCloud:**
  - Phần lớn thời gian chờ là mạng: lấy `client_id` ≈4 s và extract ≈2–4 s.
  - Prewarm chỉ giúp khi người dùng chạm sau khi warm-up đã xong (khoảng 4–6 s sau khi có kết quả). Chạm ngay thì chỉ nhanh hơn một phần.
  - Next/Previous không cải thiện; số đo dao động theo mạng.
- **Prewarm và mạng:**
  - Sau một lần search SoundCloud có kết quả (chỉ Demo), app gửi đúng một request public để lấy `client_id`.
  - Không yêu cầu track nào. Nếu thất bại, lần search sau thử lại.
  - Không log `client_id`, token hay URL.
- **Frame và CPU nền** chỉ có số After. Không có code thay đổi ở hai đường này nên không có Before để so.
- **Firebase live** vẫn chưa được nghiệm thu (BLOCKED từ TASK 19A); không đánh dấu PASS.
