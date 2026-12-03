# TASK 20 – Changelog

## Mã nguồn

**Không thay đổi.** Regression không phát hiện lỗi sản phẩm nghiêm trọng nào: mọi case fail đều do fixture, test cũ lệch hành vi, hoặc flaky (xem `TEST_RESULTS.md` §5). Vì vậy theo nguyên tắc "chỉ sửa lỗi có ảnh hưởng thực tế", không sửa code, không refactor, không thêm dependency. APK Demo có SHA-256 trùng với APK cuối của TASK 18B.

## Tài liệu mới – `docs/system/`

| File | Nội dung |
|---|---|
| `SYSTEM_OVERVIEW.md` | Mục đích, phạm vi, MVVM + Repository, sơ đồ component (Mermaid), module/package, Demo và Standard |
| `TECHNOLOGY_STACK.md` | Ngôn ngữ, Gradle/AGP, toàn bộ thư viện trực tiếp kèm phiên bản, Framework API, endpoint thực tế (YouTube, Tavily, oEmbed, Widget, API nội bộ qua yt-dlp, Firebase), xác thực và giới hạn |
| `SYSTEM_WORKFLOWS.md` | 8 luồng nghiệp vụ kèm Mermaid, class/method thực tế, xử lý lỗi |
| `DATABASE_ARCHITECTURE.md` | ERD Room v3 (9 bảng), cột/PK/FK/index, DB theo UID, prefs, thư mục, TrackKey/mediaId/origin, Guest Import |
| `SOURCE_CODE_GUIDE.md` | Lộ trình đọc source 7 bước, class quan trọng, chuỗi gọi khi phát nhạc |
| `DEFENSE_QA.md` | 32 câu hỏi bảo vệ kèm trạng thái đã triển khai / đã kiểm chứng / chưa hỗ trợ |
| `USER_GUIDE.md` | Cài APK, cấu hình build, sử dụng, xử lý lỗi thường gặp |

## Báo cáo – `docs/reports/TASK_20/`

`TASK_20_REPORT.md`, `FINAL_FEATURE_MATRIX.md`, `TEST_RESULTS.md`, `KNOWN_LIMITATIONS.md`, `USER_ACTION_REQUIRED.md`, `logs/` và 7 ảnh chụp màn hình.
