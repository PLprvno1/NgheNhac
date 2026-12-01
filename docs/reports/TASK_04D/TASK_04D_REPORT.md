c# TASK 04D – Kiểm tra lại NewPipe audio-only

**Kết quả: BLOCKED tại resolver live.** Phép thử ranh giới chạy trên NewPipe Extractor v0.27.1 và chặn một lời gọi `Downloader` trong bộ nhớ trước khi gửi HTTP. Phần bổ sung đã triển khai adapter và bộ chọn format trong Gradle opt-in, với **6 test mới đạt** trên metadata offline. Chưa có descriptor audio live, nên chưa chuyển sang PoC trên emulator. Chi phí **0 đồng**.

## Mắt xích đã kiểm tra

- Tag stable công khai vẫn là **v0.27.1**, commit `6ce85c1af05bbb854bae73f8936fd9f75bb8f9e1`. Rà `StreamingService`, `StreamInfo`, `AudioStream` và `Downloader`. `StreamInfo.getInfo` gọi `fetchPage` trước khi lấy audio/video. Audio có model riêng và cần kiểm tra `isUrl`, `DeliveryMethod`, định dạng và codec trước khi chọn cách nạp vào Media3. `getContent` có thể là manifest inline. [Release](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.1) · [StreamInfo](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/extractor/src/main/java/org/schabi/newpipe/extractor/stream/StreamInfo.java) · [Stream](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/extractor/src/main/java/org/schabi/newpipe/extractor/stream/Stream.java)
- Adapter `NewPipeAudioResolver` chỉ đọc `StreamInfo` có sẵn, kiểm tra đúng ID và chỉ nhận URI HTTPS qua bộ lọc của caller. `AudioStreamSelector` chọn trong `getAudioStreams()` theo thứ tự AAC-LC/M4A, Opus/WebM, rồi MP3. DASH/HLS, manifest inline và video không vào đường progressive. Descriptor giữ delivery method, seekability và hạn dùng nếu được cung cấp, còn log ẩn URI. `FixtureAudioResolver` tiếp tục dùng constructor cũ. [Tài liệu NewPipe](https://teamnewpipe.github.io/documentation/) · [Định dạng progressive Media3](https://developer.android.com/media/media3/exoplayer/progressive)
- Giữ pin v0.27.1. Release notes bản này ghi sửa SoundCloud/Bandcamp. Các báo cáo upstream về lỗi phát YouTube cho thấy độ tương thích có thể thay đổi, chưa xác định lỗi đó xảy ra với NgheNhac. [Release notes](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.1) · [Thảo luận upstream](https://github.com/TeamNewPipe/NewPipe/discussions/11260)

## Mốc để nối Media3

`AudioPlaybackService` hiện sở hữu một ExoPlayer và một MediaSession. Sau khi có nguồn hợp lệ, resolver chạy trên worker cho mục được chọn. Dùng UUID làm `mediaId`, giữ Content ID riêng và chỉ áp kết quả nếu yêu cầu vẫn là mục hiện tại. Session tiếp nhận URI progressive và MIME qua `MediaItem` rồi dùng `DefaultMediaSourceFactory` hiện tại. Một lỗi trên mục đang resolve cần được báo cho mục đó, giữ hàng đợi và lối xem IFrame. Tiêu chí live gồm READY, chỉ audio track được chọn, vị trí tăng, Pause/Resume và Seek khi nguồn hỗ trợ. Các bước wiring này chưa được thực hiện. [MediaItem.Builder](https://developer.android.com/reference/androidx/media3/common/MediaItem.Builder) · [DefaultMediaSourceFactory](https://developer.android.com/reference/androidx/media3/exoplayer/source/DefaultMediaSourceFactory)

## Vì sao resolver live bị chặn

**Thiếu quyền cho phương thức truy cập, chưa có lỗi kỹ thuật live để kết luận.** Xác nhận từ TASK 04C vẫn là chưa có chấp thuận của YouTube cho NewPipe. Rà danh mục developer và các công cụ thử công khai chỉ thấy công cụ thử Data API và player nhúng. Chưa xác định được sandbox hoặc video thử nào cho phép NewPipe lấy luồng audio riêng. Điều khoản YouTube giới hạn truy cập tự động, còn Developer Policies mục III.I.7–9 và III.I.14 giới hạn tách audio, phát nền và truy xuất nội dung ngoài API Services. Video công khai, video tự đăng và HTTP 200 từ Data API đều chưa cung cấp căn cứ cho phương thức cần thử. [Developer resources](https://developers.google.com/youtube/resources) · [Điều khoản](https://www.youtube.com/t/terms) · [Developer Policies](https://developers.google.com/youtube/terms/developer-policies#i-additional-prohibitions)

## Hướng khả thi

Giữ Data API cho khám phá và IFrame hiển thị cho video YouTube. Với nội dung do chủ dự án hoặc đối tác kiểm soát, có thể phục vụ **bản audio gốc riêng qua HTTPS** và phát bằng Media3. Chỉ liên kết một bài với bản audio riêng khi có định danh hoặc mapping do chủ nội dung cung cấp, cùng quyền dùng trong app và quyền phát nền nếu cần. Hướng này áp dụng cho catalog được cấp quyền, chưa giải quyết việc phát audio từ mọi kết quả YouTube. [IFrame API](https://developers.google.com/youtube/iframe_api_reference) · [Điều kiện tiếp tục](USER_ACTION_REQUIRED.md)

[Kết quả kiểm thử](TEST_RESULTS.md) · [Log resolver offline](logs/resolver-boundary.log) · [Log bộ chọn](logs/selector-check.log)
