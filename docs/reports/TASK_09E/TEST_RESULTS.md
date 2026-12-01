# Kết quả kiểm thử TASK09E

## Live YouTube – hai input mới
Task09ELiveDownloadTest, argument task09eLive=true. Video mặc định87FGM0_3QZE; lượt publication/dedup cuối dùng videoId=lGvl_94Bb_M. Assert journal chưa có trước test, createdAt sau start; không file cũ.

| Kiểm tra | Kết quả |
|---|---|
| URL bài hiện tại | Capture identity từ YouTube player; descriptor first-party đúng video |
| Cancel | Cancel khi CONNECTING, stateCANCELLED, part được dọn |
| Expired locator | Cài URL hết hạn có kiểm soát vào RAM; validator reject; retry không dùng nó |
| Retry double-click | Hai yêu cầu liền nhau chỉ một refresh/attempt mới; same job, attempts2 |
| MP3 | MediaCodec/LAME192, MPEG frame192000bit/s; output mới hoàn tất |
| MediaStore |Music/NgheNhac/, size khớp, MIMEaudio/mpeg, pending0 |
| Duplicate completed request | Submit lại2lần, same id/URI/attempts, không file mới |
| Player/Manager | Quay lại Player hiển thị Đã tải, click offline mở native |
| Offline/mini/notification | Tắt WiFi+mobile, chơi file mới, mini hiện, Home/screenoff position tăng |

Lượt Prelude:111,039s,3914194byte/163082ms. Lượt Fugue:85,670s,2796386byte/116506ms.
Fugue Home2249→3450ms; screenoff3729→4842ms. Output/hash tại logs/live-outputs.json. Hai live logs nằm youtube-live.log/youtube-final-live.log; instrumentation OK chỉ được tính PASS vì assertions kiểm file/codec/MediaStore/native thật.

## SoundCloud – BLOCKED
Lượt thật trên The Following: metadata200/ID343609555/uploader enabled, original401; SC_END_TO_END BLOCKED,newMp30. Không fallback stream hoặc website khác. Widget online PLAY/position tăng. Playlist6bài đổi I Walk With Ghosts→Life In Silico, xác minh current permalink và bỏ selection cũ. Late resolver callback và descriptor permission/header guards qua.
Source logs/soundcloud-result.json, ảnh soundcloud-online/soundcloud-blocked/soundcloud-playlist. Method trả OK nghĩa xử lý blocker chính xác, không thành công tải.

## Bộ instrumentation cuối
logs/handoff-final-tests.log: **12/12PASS**,16,913s:
- Lazy runtime1.
- Recovery3: interrupted resolving/orphan/missing, cancel nonce race, storage/timeout/cancel categories.
- Metadata/dedup1: embedded artwork conversion, MP3 byte-identical, same content/shared output/library one item/delete aliases.
- Failure3: timeout/ENOSPC partial rollback, offline+stable HTTPS recovery sau mất RAM, conversion invalid input cleanup.
- Deadline2: late response chỉ callbackTIMEOUT một lần; queued request hết hạn không gọi transport.
- Final source smoke1: default bridge live YouTube descriptor; không tạo thêm download.
- Local-first1: Player mở file đã có offline không cần IFrame.

Các ca fault/metadata dùng in-memory Room/dữ liệu test thuộc sở hữu test; không phải nguồn nghiệm thu YouTube/SoundCloud. Không làm đầy ổ đĩa, không stress.

Bản standard cuối logs/standard-final-tests.log: **3/3PASS**,14,696s: Python absent/disabled, local MP3+mini, Player downloaded offline local-first.

## Build/unit/lint
| Profile | Unit | Build/lint |
|---|---|---|
| Demo mặc định |61/61,0skip |assembleDebug/assembleDebugAndroidTest/testDebugUnitTest/lintDebug PASS |
| Standard |61/61,0skip |cùng checks PASS |
| Wrapper |build-debug.ps1 -Install |PASS đúng app/build-demo |

Lint cả hai0errors/5warnings hiện có. Không release/AAB. Kích thước/PSS cuối tại logs/build-metrics.json.

## Lượt chưa đạt đã giữ
- targeted-first-attempt.log:10/11assertions qua, cleanup metadata test xóa URI lần hai gây SecurityException sau khi file đã được xóa đúng. Sửa cleanup, metadata-final.log1/1PASS và bộ cuối12/12PASS.
- legacy-d8-cache-failure.log: chuyển conditional Python dependencies để lại D8 input map cũ ở folder dùng chung. Tách build-demo/build-standard, thêm dex dependency-profile input và build cuối PASS.
- source-smoke-profile-mismatch.log: test demo được cài cùng appstandard sau build fail nên bridge disabled/BLOCKED trước gọiextractor. Cài cùng profile, final source smokePASS; không coi đây là YouTube access denial.
- Emulator ngắt kết nối trước lượt cuối; khởi động lại khôngwipe, verify standard/demo và data sau restart.

Không cộng các rerun thành số test độc lập hoặc giấu failure ban đầu.

## Bảo toàn và cleanup
logs/room-preservation.json: integrityok/schema3/schemaSQLunchanged, toàn bộ primarykey cũ được giữ. 24local cũ nguyên;13job cũ còn,1job dở đổi interrupted; thêm2output. History/events cập nhật do playback; không reset snapshot. Owner library không chứa controlled metadatafixture, staging .part còn0. Chỉ xóa input/output test và hostDB snapshot do task tạo, không xóa nhạc cũ.

Một số logcat trước restart đã bị AVD xóa; kết quả live giữ qua instrumentation output, outputSHA256/MediaStore và ảnh chụp khi chạy. Android-final.log chứa telemetry còn lại và final checks; không tự tái dựng logcat mất thành raw log.
