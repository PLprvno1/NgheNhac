# Dọn luồng sản phẩm
## Đã thay đổi
| Thành phần | Kết quả |
|---|---|
| Main overflow | Bỏ lối vào fixture khỏi luồng thường |
| Settings | Nhóm chức năng thực; không còn panel công nghệ đầu trang/video thử |
| Developer Tools | Activity chỉ trong src/debug, exported=false; gom fixture và video mẫu |
| StreamingPocActivity cũ | Giữ cho kiểm thử cũ, không phải launcher; chỉ debug |
| Home | Bốn Quick Access; bỏ dãy shortcut/favorite lặp |
| Library | Bỏ hàng nhập/refresh lớn; scan/import/download nằm trong submenu lưu trữ |
| Download Manager | Nhãn Chuyển MP3, Thêm liên kết file; trạng thái lỗi/hủy gom Chưa hoàn tất, từng dòng giữ nguyên trạng thái thật |
| Wrapped/Smart Playlist | Chuỗi giao diện đưa vào resources; không đổi công thức |
| Icon | Recent dùng vector đồng hồ lịch sử riêng, không dùng biểu tượng mặt trăng |

Không xóa SoundCloud debug player. Các file cá nhân có tên 05B/07B/Fixture vẫn được hiển thị đúng tên metadata; không đổi tên hoặc xóa chúng để làm ảnh trông đẹp hơn. Nhạc có quyền tải vẫn giữ catalog và attribution, không biến nguồn giới hạn thành nút tải giả.

Không thêm màn chặn trước khi vào Main. Không xóa nghiệp vụ download, conversion, playlist, history, personalization hoặc snapshot. Không sửa các báo cáo TASK cũ hay dùng git reset với working tree đang có nhiều thay đổi từ trước.
