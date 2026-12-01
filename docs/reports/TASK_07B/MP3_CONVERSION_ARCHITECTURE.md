# Kiến trúc chuyển mã trên Android

DownloadRepository giữ cùng UUID, tải từ HTTPS hoặc sao chép content URI vào staging riêng. VALIDATING_INPUT kiểm tra header và track. MP3 đã hợp lệ đi thẳng đến nhánh xuất tệp và giữ nguyên byte. Với nguồn khác, một semaphore cho tối đa một encoder. MediaExtractor chọn audio track, MediaCodec giải mã định dạng nén, PCM WAV đọc theo block riêng. JNI truyền tối đa 4096 frame cho libmp3lame mỗi lần, giữ bộ nhớ giới hạn. Bảo toàn mono/stereo. 32, 44,1 và 48 kHz được giữ nguyên. Sample rate ngoài nhóm được LAME chuyển về 44,1 kHz để dùng MPEG-1 CBR 192 kbps.

Trong CONVERTING, UI dùng timestamp giải mã nếu biết tổng thời lượng. Với nguồn chưa đo được thời lượng, progress là indeterminate. Khi kết thúc, hai trường tiến độ của Room trở lại byte thực. VALIDATING_OUTPUT kiểm tra MP3 stream và duration. Tiếp đó SAVING công bố MediaStore bằng IS_PENDING. Khi hủy hoặc lỗi, cache nguồn và output bị dọn. Tệp chọn từ SAF và tệp thiết bị gốc vẫn do người dùng sở hữu, chỉ được đọc.

Room giữ **schema 3**. Journal giữ trạng thái mới theo chuỗi, khóa và URI đầu ra cũ vẫn dùng được. Với file local, cột locator có thể giữ một content URI, còn HTTPS nhập tay chỉ nằm trong RAM. Cả hai staging file có đuôi .part để recovery dọn tệp dở. Playback không tự chạy sau khi công bố. Khi chọn nghe, Media3 dùng cùng NativePlayback, AudioPlaybackService, PCM Visualizer và ListeningTracker.

