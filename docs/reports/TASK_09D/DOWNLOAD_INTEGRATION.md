# Tích hợp Download Manager

```text
Current SoundCloud Widget track
 → verify current permalink + generation
 → cùng PythonMediaResolver worker/runtime
 → soundcloud_resolver / SoundcloudIE
 → original download permission + endpoint
 → SoundCloudDirectDescriptor
 → registry RAM / confirmation cũ
 → TransferService / DownloadRepository / AudioDownloadClient cũ
 → MP3 sẵn có hoặc MediaCodec → LAME4.0 CBR192
 → validate → MediaStore Music/NgheNhac/
 → local_tracks / Nhạc đã tải → Media3 cũ
```

Phép thử live dừng ở permission/endpoint; các bước sau descriptor chưa có kết quả file SoundCloud để nghiệm thu.

## Handoff và chống trùng
Namespace YTDLP_SOUNDCLOUD:canonicalPermalink tách nguồn trực tiếp khỏi mapping cũ; không dùng mapping để fallback hoặc nhận file cũ là output thử nghiệm. Lookup job trước extraction: COMPLETED còn file thì mở offline, job pending thì mở manager. Unique index sourceKey/submit guard của repository tiếp tục chặn hai job cùng nguồn. Chưa kiểm duplicate với file SoundCloud live vì chưa tạo được file đầu tiên.

Registry giữ locator/header trong RAM; task.url network vẫn rỗng. Service phải tìm lại source đã đăng ký trước submit. Attribution chỉ lưu title/creator/license/canonical page/method, không media locator. Sau process death cần resolve lại, không hứa resume locator cũ.

## Trạng thái thực
| Trạng thái | Nguồn hiển thị |
|---|---|
| Đang xác định nguồn | Identity callback/resolver chưa trả kết quả |
| Đang tải | Job CONNECTING/DOWNLOADING, progress byte thật trong manager |
| Đang chuyển đổi | Job CONVERTING, tiến độ encoder hiện có |
| Đã tải | COMPLETED và output còn trong MediaStore |
| Tải thất bại | Job FAILED hoặc resolver runtime/timeout/extractor failure |
| Không khả dụng | Download disabled/limit/auth/unsupported source, có thông báo cụ thể |

Không tạo job/download notification khi resolver chỉ trả BLOCKED. Không dựng phần trăm giả. Khi có file MP3 gốc, pipeline cũ có thể giữ nguyên MP3; các format cần chuyển dùng LAME192. Nhánh original-to-file này chưa được chạy thành công với SoundCloud trong TASK09D.

Không thay Room schema, AudioConverter/Mp3Encoder, native player/service hoặc UI XML. Chỉ mở rộng phạm vi transport cho source SoundCloud đã xác minh; validator URL file thường và validator YouTube riêng giữ hạn chế cũ.
