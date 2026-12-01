# Hệ thống tải cuối TASK 09E

```mermaid
flowchart LR
  Y[Video ID hiện tại] --> R[Resolver embedded]
  C[Current SoundCloud permalink] --> R
  H[HTTPS file hợp lệ] --> D[DownloadRepository hiện có]
  R -->|descriptor hợp lệ| D
  R -->|không được truy cập| U[Thông báo tiếng Việt]
  D --> M[MP3 gốc hoặc MediaCodec và LAME192]
  M --> V[Validation và SHA256]
  V --> S[MediaStore Music/NgheNhac]
  S --> L[Nhạc đã tải và player native hiện có]
```

## Cơ chế thống nhất
Một DownloadRepository/TransferService/AudioDownloadClient, một Python runtime và worker chung, cùng MP3 encoder và AudioPlaybackService. Không thêm ExoPlayer hoặc backend. YouTube giữ extractor/client/transport policy09C; bổ sung album hint tùy chọn, không đổi phương thức truy cập.

OnlineDownloadAction dùng cùng journal cho Player/Manager/library. Namespace trực tiếp đọc được cả khi Python bị tắt: file đã có vẫn mở native offline, không phụ thuộc IFrame đang tải được hay không. Trước khi hiển thị/mở Đã tải đều qua resolve/published; lifecycle và LiveData làm mới trạng thái khi quay lại Player.

Trong demo, YouTube/SoundCloud trực tiếp không fallback mapping. Bản gọn giữ tương thích đường nguồn độc lập cũ nhưng không được tính là thành công Direct Resolver.

## Chống trùng
- Canonical video ID/permalink/URL và unique sourceKey ngăn nhiều job cùng input; control executor và active/refresh ticket chặn double-click/concurrent retry.
- Trước publication, SHA-256 so file hoàn chỉnh với output đã quản lý có cùng kích thước và còn đọc được. Byte giống hệt thì dùng cùng MediaStore URI, không tạo bản sao vật lý.
- Khóa publication bao phủ so hash/ghi/commit và xóa file. Library gộp URI thành một item.
- Hai nguồn khác nhau có thể có hai journal references tới một file. Khi người dùng xác nhận xóa file, các references completed của file đó được gỡ cùng nhau.
- Không dùng suy đoán tên bài/artist để gộp cover, remix hoặc bản thu khác.

## Giới hạn phạm vi
Dedup nội dung là byte-identical trong các output do Download Manager quản lý; không phải acoustic fingerprint hay quét toàn bộ nhạc thiết bị. Nhánh SoundCloud original→file chưa được xác nhận live vì401; không lấy kết quả YouTube/fixture làm bằng chứng cho SoundCloud.
