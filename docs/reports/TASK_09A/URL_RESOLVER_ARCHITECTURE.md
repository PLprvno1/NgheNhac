# Kiến trúc URL Resolver
Các class mới trong data/download/resolver:
- ResolverRequest: UUID, provider, content ID, canonical page, authorization reference, generation và AtomicBoolean cancellation.
- ResolvedAudioSource: metadata tối thiểu, media locator chỉ trong RAM, format/codec/duration hint.
- ResolverException: lỗi theo mã.
- PythonMediaResolver: Java adapter, bridge reflection và worker/deadline.

Module pythonresolver có EmbeddedPythonBridge và audio_resolver.py. Không có bảng Room mới. Không cần tạo một framework adapter lớn hoặc sao chép engine.

## Thứ tự và handoff
File hoàn thành còn tồn tại được DownloadRepository.resolve kiểm trước. Mapping/catalog độc lập và URL file trực tiếp giữ DownloadSourceResolver cũ. Chỉ CCC đã duyệt mới vào Python adapter. Nếu không có nguồn phù hợp thì trả thiếu quyền/không hỗ trợ, không fallback sang cover/remix.

Python → JSON tối thiểu → Java kiểm UUID/generation/provider/page/content/license/ID extractor, title/creator, locator/format và cancellation → registerResolved giữ Source trong RAM → TransferService tìm source bằng key → pipeline cũ.

Không gửi API key, account/cookie, DB hoặc playlist sang Python. Descriptor không có content-length/expiry chắc chắn ở nguồn này nên trả null; headers rỗng. Không lưu locator vào Room. Không serialize result ra logs.

## Bất đồng bộ và hủy
Một worker extraction, tối đa hai request chờ; queue đầy trả BUSY. Executor riêng không dùng libraryWorker. Deadline40s tính cả chờ; network request12s. UI có trạng thái/progress indeterminate, không phần trăm giả.

Hủy trước start bỏ transport; đang extraction đánh dấu token; sau descriptor nhưng trước handoff kiểm token lại. Callback main kiểm generation và Activity lifecycle. Sau handoff, Download Manager chịu trách nhiệm hủy download/conversion như cũ. Không tuyên bố hard cancellation: CPython/socket có thể còn chạy tới timeout; kết quả muộn không được tạo job.

Developer Tool onStop invalidates request; mở Player đơn thuần không khởi chạy Python.
