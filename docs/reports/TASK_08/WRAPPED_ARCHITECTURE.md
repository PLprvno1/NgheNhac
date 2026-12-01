# Kiến trúc Wrapped

WrappedActivity dùng cùng PersonalizationModel và ListeningStatistics của TASK 07, không thêm tracker. Tổng hợp trên libraryWorker, generation bỏ kết quả kỳ cũ. Period.YEAR được bổ sung vào aggregate chung; ordinal các kỳ cũ giữ nguyên và màn Statistics hiện hữu tiếp tục 7/30/all.

Scaffold Activity XML/ViewBinding; nội dung story native, gradient gốc hero_panel, nút Trước/Tiếp/Xem lại, toolbar đóng, bộ chọn kỳ. Có fade nhẹ theo trạng thái animation hệ thống. Không tự chạy nhạc nền.

Sáu trang: tổng phút/lượt; top track + artwork nếu có; top 5 tracks; top 5 artists; ngày hoạt động/ngày nghe nhiều nhất; playlist nổi bật. Chỉ render số hàng có thật. Tổng thời gian bằng 0 hiển thị empty CTA; có thời gian nhưng chưa qualified thì không tạo top theo lượt.

Trang playlist chỉ đưa vào file còn đọc được. Play/Lưu do người dùng chủ động, dùng NativePlayback và PlaylistDialogs. Mở Wrapped không tạo playlist.

Chia sẻ: render Bitmap/Canvas 900×1400, logo waveform/text NgheNhac gốc, preview Material dialog, worker ghi cache/wrapped, FileProvider .downloadfiles, ACTION_SEND image/png, ClipData và FLAG_GRANT_READ_URI_PERMISSION. Đường dẫn được giới hạn qua cache-path wrapped_cards; không phát tán source URI.

Card có thể được co tỷ lệ khi nội dung dài. PNG cũ hơn 24 giờ được dọn lúc tạo card tiếp theo; Android cũng có thể xóa cache. Không tự đăng mạng xã hội.
