# TASK 04B – Nghiên cứu và PoC phát audio online

**Trạng thái** Hoàn tất nghiên cứu và PoC debug.

**Kết luận**  
**GO** cho kiểm chứng kỹ thuật audio-only qua Media3 trong debug.  
**CONDITIONAL GO** cho danh mục mở có tuyển chọn hoặc Navidrome với thư viện đủ quyền.  
**NO-GO** cho việc tự động chuyển kết quả YouTube sang audio-only hoặc chọn một catalog phổ biến phủ cả Việt Nam và quốc tế với 0 đồng, không thuê bao, trong các nguồn đã khảo sát.

Nghiên cứu và PoC thực hiện ngày 28/11/2026 tại bản sao `F:\NgheNhac`. Đường dẫn `D:\Android\NgheNhac` trong brief không có trên máy hiện tại. Working tree sạch khi bắt đầu. Chi phí phát sinh **0 đồng**.

## Kết quả

- Giữ YouTube Data API cho Home/Search/Channel/Playlist và IFrame hiển thị. Data API trả định danh và metadata video. Developer Policies giới hạn tách audio, phát nền bằng player không hiển thị và sửa chức năng của YouTube Player. [Phân tích](YOUTUBE_AUDIO_FEASIBILITY.md) · [Google Developer Policies](https://developers.google.com/youtube/terms/developer-policies)
- Đã đọc source ở HEAD có commit pin của NewPipe Extractor, NewPipe, Metrolist, SimpMusic, InnerTune, OuterTune và Navidrome. Mô hình ID ổn định, resolver theo nhu cầu, cache URL trong bộ nhớ và phân loại lỗi là những phần có thể áp dụng. Phương thức truy cập nguồn và nghĩa vụ GPL được đánh giá riêng. [Rà mã nguồn](OPEN_SOURCE_REVIEW.md)
- **TECHNICAL POC SUCCESS.** Pixel_4 phát MP3 progressive HTTPS của Commons bằng ExoPlayer hiện tại, chọn audio track, không chọn video track. Bản 170.966 giây bắt đầu khi buffer tới 59.112 giây. MediaSession phát audio được từ nguồn thử nghiệm qua mạng mà không cần lấy toàn bộ file trước.
- **MUSIC SOURCE VERIFIED – phạm vi hai bản thu thử nghiệm.** PoC B tìm “Anchors Aweigh” qua MediaWiki và trả hai bản thu đủ quyền, có metadata và playback thật. CDN cũng trả HTTP 429 trong lượt sau, cho thấy giới hạn nguồn khi thử lặp lại. Dùng loopback và MP3 tự tạo để kiểm tra luồng điều khiển một cách tách biệt. [Kiểm thử](TEST_RESULTS.md)
- **POPULAR MUSIC CATALOG VERIFIED – chưa đạt.** Audius trả metadata cho một số truy vấn nghệ sĩ/ca khúc, chủ yếu qua remix, cover hoặc uploader khác. Spotify/MusicKit không đáp ứng ngân sách và cách tích hợp native. Zing MP3/NCT chưa có điều kiện tích hợp đủ rõ. [Nghiên cứu nguồn](AUDIO_SOURCE_RESEARCH.md) · [Điểm và điều kiện](SOURCE_COMPARISON.md)
- **PRODUCTION INTEGRATION READY – chưa đạt.** Debug PoC tái sử dụng service và UI hiện có. Production cần nguồn đã xác minh quyền, danh mục, giới hạn gọi, phục hồi URL và quyết định của người dùng. Snapshot PoC có phạm vi local; chưa triển khai lưu và khôi phục online. [Kiến trúc](POC_ARCHITECTURE.md)
- IFrame hiển thị, phát video thử từ TASK 04 và tạm dừng native trong phép thử riêng. Lượt gọi Data API live trên AVD mới trả HTTP 403. Kết quả live đó chưa được xác minh lại trong TASK 04B. [Kiểm thử](TEST_RESULTS.md)

## Quyết định tiếp theo

Giữ YouTube làm luồng khám phá/video. Nếu mục tiêu là demo trải nghiệm nghe native, dùng nguồn mở có bản thu đã duyệt. Nếu mục tiêu là nghe thư viện sở hữu ở ngoài thiết bị, xem xét Navidrome/OpenSubsonic trên PC sẵn có. Nếu phải có kho V-pop và nhạc quốc tế mainstream, bước tiếp theo là xác nhận hợp tác và quyền phát theo lãnh thổ, cùng chi phí. [Kế hoạch migration](MIGRATION_PLAN.md) · [Việc cần quyết định](USER_ACTION_REQUIRED.md)
