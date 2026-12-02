# Changelog
02/12/2026.
## Production
- DownloadFileStore.java: published validation kiểm MPEG audio/sample và size dương.
- DownloadDao.java: query reconcilable, không đổi schema.
- DownloadRepository.java: startup reconcile, phục hồi missing giữ identity, sửa TrackKey journal, cleanup staging có phạm vi, dismiss lỗi không xóa file.
- DownloadManagerActivity.java: xử lý click row lỗi và guard Completed trước mở offline.
- strings_download_integrity.xml: thông báo tiếng Việt cho dismiss record.
## Tests
- Task13IntegrityTest, Task13ProcessTest: fixture corruption/repair/cleanup/process-kill.
- Task13ManagedUiTest, Task13LiveTest, Task13OfflineTest: UI, tải mới và offline hai profile.
- Task09ERecoveryTest: tên orphan fixture đổi sang UUID.part theo hợp đồng staging mới.
## Giữ nguyên
Room schema3, API key/cloud, dependency/SDK, converter/player/runtime architecture. Không release/AAB, không ZIP, không commit/push.
