# Hỗ trợ LRC và TXT

- UTF-8 với hoặc không BOM. Dòng xuống bằng LF, CRLF hoặc CR. Giới hạn 256 KiB và 6.000 dòng sau khi xử lý. LRC cần ít nhất một dòng có thời gian và văn bản. TXT cần ít nhất một dòng có văn bản.
- Đọc `[mm:ss]`, `[mm:ss.xx]`, `[mm:ss.xxx]` và nhiều mốc ở đầu một dòng. Giây trong khoảng 00–59. Sắp xếp tăng dần. Nếu trùng timestamp, lấy mục cuối trong file. Dòng timestamp rỗng kết thúc highlight tại mốc đó. Bỏ qua timestamp sai và tag lạ.
- Nhận `ti`, `ar`, `al`, `au`, `by` và `offset`. Khi có nhiều tag offset, lấy giá trị hợp lệ cuối cùng. Các tag thời gian theo từ của Enhanced LRC không được dùng để đồng bộ.
- Mốc phát thực tế = timestamp − offset LRC + offset người dùng. Tag LRC dương dịch lời sớm hơn. Nút **Sớm hơn** giảm offset người dùng 500 ms và **Muộn hơn** tăng 500 ms. Phạm vi thủ công ±60 giây. **Đặt lại** đưa offset thủ công về 0 và giữ tag LRC gốc.
- TXT giữ văn bản và dòng trống. Chỉ LRC có highlight, cuộn theo nhạc và tua bằng dòng lời.
