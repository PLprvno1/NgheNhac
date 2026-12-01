# Khả năng theo nguồn
| Nguồn | Nhận diện | Resolver/download | Bằng chứng |
|---|---|---|---|
| CCC Lightningtalks |Canonical page + slug + CC BY4.0 registry |PASS LEVEL 8, opt-in Python |Live Android extraction, file thật, offline/background |
| YouTube đã mapping vxZL0Fizx-E |videoId hiện tại + canonical watch URL |PASS nguồn độc lập CC0, không dùng Python |File cũ2.783.819 byte còn hợp lệ, MP3 native; capability đổi video được test |
| SoundCloud Open Goldberg Variatio7 |permalink track hiện tại |PASS mapping FMA CC0, không dùng Python |File cũ3.490.627 byte hợp lệ; Widget real Play/progress/Pause, Đã tải |
| YouTube chưa mapping |videoId của item, không phải playlist |BLOCKED direct extraction; AUTHORIZATION_REQUIRED |Adapter không gọi Python |
| SoundCloud chưa mapping |Widget track permalink/index, invalidates state cũ |BLOCKED direct extraction; AUTHORIZATION_REQUIRED |Không đọc stream Widget |
| HTTPS file độc lập hợp lệ |File URL qua validation/quyền lưu |Giữ chức năng cũ |Chặn private endpoints/redirect bất hợp lệ, verify input |
| SAF/local file |content URI được cấp quyền |Giữ conversion cũ |Codec/cancel hồi quy |
| Playlist/live/HLS/DASH/DRM |Không nhận |NOT_SUPPORTED |Không adapter/downloader cho chúng |

OnlineDownloadAction tiếp tục dùng sourceKey/generation có sẵn. Không sửa IFrame/Widget hoặc session identity. UI trạng thái Đang chuyển đổi được phân biệt với Đang tải theo state thật. Hai mapping được xác minh lại trên **file đã tải**, không tải lại bản ghi để làm đẹp báo cáo.

YouTube Data API/IFrame cung cấp identity/player, không tự cấp quyền tải MP3. Widget permalink cũng chỉ định danh track. Giữ các giới hạn đã có; không nghiên cứu lại hoặc giải challenge.
[YouTube Search](https://developers.google.com/youtube/data/reference/rest/v3/search), [IFrame](https://developers.google.com/youtube/iframe_api_reference), [YouTube policies](https://developers.google.com/youtube/terms/developer-policies), [SoundCloud Widget](https://developers.soundcloud.com/docs/api/html5-widget), [SoundCloud terms](https://developers.soundcloud.com/docs/api/terms-of-use).
