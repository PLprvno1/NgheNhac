# Log thực và cách đọc
Các log từ PowerShell UTF-16 đã chuyển UTF-8; URL và credential được lọc. Không có raw info_dict, DB, APK hoặc file nhạc.
- build-plugin-initial thất bại do khai báo plugin Android library version lặp; module/final builds đã đạt.
- live-initial dừng ở descriptor/handoff do redirect mirror quá hẹp; live-android-pipeline và runtime events ghi thành công sau sửa.
- instrument-normal-initial có1failure assertion slash JSON; sửa assertion đọc fieldJSON, bản cuối8/8.
- providers-initial: SC đã đạt, script tìm sai nhãn video mẫu; youtube-recheck đạt playing thật.
- data-cleanup-initial đã đạt DB/source/local-first nhưng thiếu một Back khi cleanup; data-and-source-final đạt cả cleanup.
- Lint trước11 gồm cache tin version mới; clean offline cuối5. Không sửa dependency để làm số warning thấp.
- Clock/PID/position thay đổi theo lượt smoke. Dữ liệu nghe tăng do playback thật; baseline row hashes vẫn giữ.
- Fault injection timeout/init/cancel là kiểm thử điều khiển; không coi là đã phá/hard-kill runtime hoặc socket live.
