# Room 2 → 3

App đăng ký 1 → 2 và 2 → 3. Schema 3 được export trong `app/schemas`. Migration bổ sung bảng `download_tasks` và unique index `sourceKey`. Bảng chứa UUID, trạng thái, số lần, byte, thời điểm, metadata file, URI và TrackKey. Bản tải giữ URI ngay từ giai đoạn SAVING để khôi phục hoặc dọn mục pending. Cột URL dự trữ không chứa URL cho tác vụ mới. Khóa tệp trực tiếp là hash và địa chỉ nhập tay chỉ ở RAM trong phiên tải.

Instrumentation kiểm tra migration trực tiếp 2 → 3 với dữ liệu đại diện trong cả tám bảng, cùng chuỗi 1 → 2 → 3 từ fixture của TASK 06. Cài debug in-place trên Pixel_4 giữ database hiện có. Kho Lyrics và Playback Snapshot vẫn dùng cơ chế hiện tại.

