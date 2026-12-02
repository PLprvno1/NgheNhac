# Download architecture
Ngày: 02/12/2026. Baseline TASK12A, Room schema3, một Media3 player/service, một Python runtime opt-in.

```mermaid
flowchart LR
 UI[Player / Download Manager] --> R[Source resolver hiện có]
 R --> S[TransferService]
 S --> J[DownloadRepository + Room journal]
 J --> T[HTTPS / content URI → UUID staging]
 T --> V[Validate input]
 V -->|đã là MP3 hợp lệ| O[Validate output]
 V -->|format cần đổi| C[MediaCodec → LAME192]
 C --> O
 O --> M[MediaStore pending → write → publish]
 M --> D[Completed]
 D --> Q[Reconcile URI / size / MPEG track]
 Q -->|hợp lệ| L[Library / local-first / native player]
 Q -->|không dùng được| F[Failed missing, giữ identity]
 F -->|file/quyền được phục hồi| Q
```

## Trạng thái
QUEUED → CONNECTING/DOWNLOADING hoặc VALIDATING_INPUT cho input local → CONVERTING nếu cần → VALIDATING_OUTPUT → SAVING → COMPLETED. RESOLVING cho nguồn locator động; FAILED/CANCELLED là terminal. Progress transfer lấy byte thật; conversion lấy timestamp PCM, không dùng timer giả.

Nguồn HTTPS thông thường dùng URL ổn định, không credentials/query. Locator trực tiếp giữ trong RAM; retry nền tảng đi qua DownloadSourceRefresh từ canonical identity, không tái dùng signed URL trong Room. Source-specific access rules giữ nguyên.

## Bổ sung TASK13
- published() kiểm URI, size dương, pending=0 nếu MediaStore, mở được descriptor và có track audio/mpeg với sample thật.
- Reconciliation khi startup, Manager resume/file observer và resolve trước khi mở downloaded.
- Giữ URI/TrackKey của FAILED/missing để có thể kiểm tra lại. File phục hồi hợp lệ → COMPLETED; không đổi completedAt.
- Chuẩn hóa TrackKey journal thành LOCAL:<localUri> khi output hợp lệ; không rewrite quan hệ thư viện cũ.
- dismissFailure chỉ xóa journal terminal lỗi/hủy, không xóa file/playlist/favorite/history. Không cho dismiss job đang hoạt động.
- Cleanup staging chỉ UUID.part và UUID.encoded.part trong cache downloader.

Không thay encoder, service/player, schema, SDK hoặc dependency. Không hỗ trợ Range resume; retry tải lại từ đầu.
