# Audio Resolver độc lập

`StreamingPocActivity` gọi `FixtureAudioResolver.resolve(contentId)` khi người dùng chọn **Thử Audio Resolver · AAC và Opus**. Resolver tra hai fixture trong bộ nhớ theo ID đã đăng ký và trả `AudioStreamDescriptor`. ID lạ, rỗng hoặc chuỗi URL nhắm trực tiếp vào resolver trả kết quả vắng mặt. Activity hiển thị lỗi nguồn nếu thiếu descriptor.

Descriptor có định danh nội dung, địa chỉ playback, MIME, container, codec, bitrate danh định và thời lượng. Địa chỉ fixture nằm trong allowlist debug. Hạn dùng chưa được khai báo vì hai fixture có địa chỉ cố định trong lúc server chạy. Media3 kiểm tra khả năng seek theo đặc điểm tệp và HTTP Range. `toString()` chỉ in ID và format, không in địa chỉ.

| ID fixture | Nguồn | Container / MIME | Codec | Độ dài danh định |
|---|---|---|---|---:|
| `fixture-aac` | Sine tự tạo 330 Hz | M4A / `audio/mp4` | AAC-LC `mp4a.40.2` | 36 giây |
| `fixture-opus` | Sine tự tạo 440 Hz | WebM / `audio/webm` | Opus | 150 giây |

`NewPipeDescriptorProbeTest` dựng `StreamInfo` và `AudioStream` offline bằng API công khai của thư viện. Tập video được kiểm tra riêng. Test chuyển MIME, suffix, codec, bitrate và duration sang descriptor của app, đồng thời phân biệt URL với manifest inline. Các địa chỉ mẫu dùng miền `example.invalid`. [AudioStream](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/extractor/src/main/java/org/schabi/newpipe/extractor/stream/AudioStream.java) · [StreamInfo](https://github.com/TeamNewPipe/NewPipeExtractor/blob/v0.27.1/extractor/src/main/java/org/schabi/newpipe/extractor/stream/StreamInfo.java)

Phần tra cứu fixture không gọi mạng. ExoPlayer đọc HTTP ngoài UI thread khi play hoặc seek. Hai mục chỉ được tạo khi người dùng nhấn nút debug. Khi có nguồn được phép, adapter bất đồng bộ cần timeout, hủy kết quả cũ, gộp request cùng ID, làm mới URL theo hạn dùng và giữ cache trong bộ nhớ. Lỗi quyền, 403, xác thực hoặc vùng không hỗ trợ phải dừng. Lỗi mạng, timeout, 429 và địa chỉ hết hạn cần giới hạn số lần thử tương ứng với chính sách của nguồn.
