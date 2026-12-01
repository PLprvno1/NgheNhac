# Rà soát điều hướng
| Luồng | Trạng thái/evidence |
|---|---|
| Home/Search/Library/Favorites | PASS chuyển tab; giữ Main làm launcher |
| Search local → Full Player → Android Back | PASS giữ query/results và Mini |
| Search SoundCloud → Widget → Back | PASS ảnh thực giữ query và 17 kết quả; tên bài có thể được metadata cập nhật |
| YouTube result → official IFrame | PASS sự kiện playing và ảnh thực |
| Full Player → Mini/launcher | PASS không tạo player mới; native background có notification |
| Queue Next/Previous, Shuffle/Repeat | PASS; snapshot assertion đợi debounce180ms |
| Kéo Queue | PASS thứ tự upcoming thay đổi, vẫn19 phần tử trong ca thử |
| Playlist cũ → chi tiết → thêm bài | PASS mở màn, không sửa dữ liệu playlist |
| Library submenu → Download Manager/Offline | PASS |
| Settings → About/licenses/Developer Tools | PASS; toolbar/system Back trong smoke |
| Wrapped → preview → Android chooser | PASS |

Đã giữ entry identity của queue/playlist. Không thay Activity launch semantics của engine. Khi kiểm thử qua adb, dùng CLEAR_TOP|SINGLE_TOP để tránh tự tạo lại Main ngoài ý muốn; các lỗi harness trước đó không được suy thành lỗi app.

Kiểm thử không bao phủ mọi back stack khi process bị hệ thống thu hồi. Snapshot được dùng lại sau force-stop/start; schema/engine snapshot không đổi. Các thao tác xóa playlist/history/file không chạy để giữ dữ liệu cá nhân.
