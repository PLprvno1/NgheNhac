# Acceptance matrix U01–U20
01/12/2026. Kết quả mới của TASK12A; không kế thừa PASS từ TASK10/12. Phạm vi mỗi dòng phải đọc cùng evidence và giới hạn.

| ID | Action / expected | Actual mới | Status | Evidence / giới hạn |
|---|---|---|---|---|
| U01 | Home shortcuts → đúng màn; mini buttons phản hồi | Home→Downloads/History/Daily Mix, Mini toggle/open Full được thao tác | PASS | Task12AActionsTest.homeShortcutsAndPlayerButtons; không coi mọi card là covered |
| U02 | Search → kết quả thật → mở nguồn | YouTube/SoundCloud query thật trả kết quả, mở YOUTUBE/SOUNDCLOUD | PASS | functional-final và logcat Task12A; kết quả query cụ thể |
| U03 | Library tìm/mở playlist | Query tên, mở playlist vừa sửa và phát entry đầu | PASS | Task12AFlowTest; DB entry TrackKey đối chiếu |
| U04 | Favorite sync/add/remove | Thêm từ Search, có trong Favorites, bỏ và kiểm DB | PASS | Task12AFlowTest; favorite mới cleanup |
| U05 | Offline mini không hiện queue parked khi online | Kiểm thử ownership chạy lại trong regression | PASS | playback-regression.log |
| U06 | Reload lifecycle không dùng generation cũ | Worker latch + stop/start + generation tăng + release worker không crash | PASS | Task12AFlowTest.offlineReloadGenerationInvalidatesStoppedWork; không exhaust mọi scheduling |
| U07 | Theme light/dark/system | Chạy lại feature/theme regression | PASS | playback-regression.log; không suy ra TalkBack/font scale |
| U08 | Focus/manual pause/sleep | Chạy lại audio tools regression | PASS | playback-regression.log; không physical headset |
| U09 | Manual lyrics | Regression isolated LRC save/offset, cleanup | PARTIAL | Task10FeaturesTest chạy mới; UI editor/import picker chưa đủ |
| U10 | Smart Mix/EQ/Visualizer action | Mix refresh/play/shuffle/save-cancel, track unique; effects regression | PARTIAL | Task12AActionsTest; không mọi EQ preset, device-specific effects |
| U11 | Corrupt/future snapshot an toàn | Snapshot test isolated prefs chạy mới | PASS | playback-regression.log |
| U12 | Artwork/drag/accessibility | Reorder menu và player gestures có kiểm tra; artwork/drag exhaustive chưa chạy lại riêng | PARTIAL | playlist entryId trước/sau, không dùng unit cũ thay UI proof |
| U13 | Local search thật và no-results | Query title file thật → play; UUID query → count0 và message | PASS | Task12AFlowTest/RecoveryTest; không nghiệm thu mọi dấu/ngôn ngữ |
| U14 | Online phát và chuyển nguồn | Search-open đạt; progress/source-switch kiểm riêng regression | PASS | playback-regression.log; không mọi video/track |
| U15 | Playlist CRUD/reorder/reopen/play/delete | Tất cả action chính qua UI, kiểm Room sau mỗi bước | PASS | Task12AFlowTest; cover/system import chưa thử |
| U16 | History/Recommendation/Wrapped nội dung/action | History click→playing, mix nonempty/unique; Wrapped ALL/6pages/Previous/Replay | PASS | Task12AActionsTest; không đánh giá chất lượng recommendation |
| U17 | Download mới/reconciliation sâu | Theo yêu cầu để TASK13; offline dùng file thật có sẵn | NOT_TESTED | Không lấy file cũ để báo tải mới PASS |
| U18 | Mini/Full/seek/next/previous/shuffle/repeat/queue | Bấm controls/seek gesture/open queue; playback regression | PASS | UI Action test + native regression tách riêng |
| U19 | Settings/menu/navigation | 7 destination buttons, Back, privacy open/cancel; Home shortcuts | PARTIAL | Các action đã test PASS; import/cover/share/clear history/revoke chưa thực hiện |
| U20 | Mất mạng/file thiếu/race/rapid action | File thiếu không thay phiên; lifecycle guard đạt; offline→retry test và source stale regression | PASS | Không benchmark stress; retry download thuộc TASK13 |


Final matrix: 15 PASS, 4 PARTIAL, 1 NOT_TESTED. Playback regression 7/7 PASS (103.199s).