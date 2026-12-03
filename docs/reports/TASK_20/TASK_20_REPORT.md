# TASK 20 – Final Testing & Handover: Báo cáo

**Trạng thái bàn giao: PARTIAL.**
- Sản phẩm, regression, tài liệu và APK đã sẵn sàng.
- Firebase live vẫn **BLOCKED**; điện thoại thật **NOT_TESTED**.
- Ứng dụng **không** được tuyên bố là đủ điều kiện phát hành công khai, vì SoundCloud native và tính năng tải dùng API nội bộ (chỉ Demo).

## 1. Lỗi đã sửa

Không có. Regression không tìm thấy lỗi sản phẩm nghiêm trọng, nên không sửa mã nguồn để tránh rủi ro ở giai đoạn cuối.

## 2. Kết quả kiểm thử (tóm tắt; chi tiết ở `TEST_RESULTS.md`)

| Hạng mục | Kết quả |
|---|---|
| Build / Unit / Lint, Demo | PASS · 92/92 · 0 lỗi (11 cảnh báo, bằng baseline) |
| Build / Unit / Lint, Standard | PASS · 92/92 · 0 lỗi (6 cảnh báo) |
| Instrumentation Demo (18 lớp, 52 case) | 47 PASS / 5 FAIL. 5 case fail đều do fixture, test cũ lệch hành vi hoặc flaky; không có lỗi sản phẩm |
| Instrumentation Standard (6 case) | 6/6 PASS |
| E2E SoundCloud → phát nền 4 phút tắt màn hình → chuyển bài → Thư viện → Playlist | PASS |
| E2E offline (local + thông báo SoundCloud chưa tải) | PASS |
| Smoke Standard | PASS |
| AccountSession, dữ liệu riêng, Khách, snapshot khi đổi scope (`Task19AAccountTest`) | PASS: Demo 8/8, Standard 3/3 |
| Rà soát bảo mật (log, secret, migration, manifest, foreground service) | PASS. Giới hạn: APK debug chứa key demo |
| Firebase live | BLOCKED |
| Điện thoại thật | NOT_TESTED |

## 3. Lỗi và giới hạn còn tồn đọng

Xem `KNOWN_LIMITATIONS.md`. Các điểm chính:
- Firebase live chưa nghiệm thu.
- Nguồn SoundCloud/YouTube có giới hạn pháp lý và kỹ thuật.
- Chưa có Cloud Sync.
- Một số test legacy phụ thuộc fixture.

## 4. Dữ liệu được bảo toàn

- Prefs (20 file) và DB (`nghenhac.db`, `-wal`, `-shm`, `task13-process.db`) trùng từng byte với bản backup trước task.
- Row-diff 0/0 ở mọi bảng, `integrity ok`, `user_version 3`. Danh sách file trong `files/` không đổi.
- Không wipe, không uninstall app, không clear data.

## 5. APK bàn giao (bản debug, không ký release)

| Profile | Đường dẫn | Dung lượng | SHA-256 |
|---|---|---|---|
| Demo | `app/build-demo/outputs/apk/debug/app-debug.apk` | 60.148.278 byte (≈ 57,4 MB) | `60AD13E165F045E90FEC9D1B656337F09AE765A52797A9B6CBACE70E19D77C09` |
| Standard | `app/build-standard/outputs/apk/debug/app-debug.apk` | 15.384.274 byte (≈ 14,7 MB) | `ADABD40902E810BED2E2A45183222C12711DB4037823459F4237E14BCFEC3E22` |

- Demo đã được cài lại trên Pixel_4 và mở thành công (màn Login, giống trạng thái trước task, 0 crash).
- Không tạo khoá ký release, không phát hành, không commit hay push.

## 6. Tài liệu hệ thống

`docs/system/`: `SYSTEM_OVERVIEW.md`, `TECHNOLOGY_STACK.md`, `SYSTEM_WORKFLOWS.md`, `DATABASE_ARCHITECTURE.md`, `SOURCE_CODE_GUIDE.md`, `DEFENSE_QA.md` (32 câu), `USER_GUIDE.md`. Nội dung được đối chiếu với source thực tế: schema Room export, Gradle, entity/DAO, endpoint trong code.

## 7. Ràng buộc được giữ

- Java/XML, Room v3, Firebase Auth, Media3; một ExoPlayer và một MediaSession.
- Không thêm dependency, không thêm tính năng, không sửa resolver.
- Working tree của người dùng được giữ nguyên; chỉ thêm file tài liệu và báo cáo.

Dừng tại TASK 20 – task cuối của dự án.
