# Đề xuất kiến trúc TASK 01

## Hai luồng phát

```mermaid
flowchart LR
    UI["Activity / Fragment Java + XML"] --> VM["ViewModel và trạng thái UI"]
    VM --> Repo["MusicRepository"]
    Repo --> Search["SearchProvider / MetadataProvider"]
    Search --> YouTube["YouTube Data API"]
    Search --> Local["SAF / MediaStore"]
    Search -. nguồn bổ sung .-> Indie["Audius"]
    Repo --> Room["Room: playlist, lịch sử, yêu thích"]
    VM --> Resolver["PlaybackResolver: quyền phát theo bài"]
    Resolver --> Web["YouTube IFrame trong Activity"]
    Resolver --> Native["Media3 + MediaSessionService"]
    VM --> Lyrics["LyricsProvider: LRC được phép, sau đó API"]
```

Luồng **video nhạc YouTube** chạy trong Activity có player hiển thị, dùng điều khiển của YouTube và gợi ý mở liên kết chính thức khi video không nhúng được. Khi Activity rời foreground, ngừng playback. Theo dõi IFrame events để cập nhật trạng thái playback, giữ attribution và không che player. Các hành vi như audio-only, PiP cho video nhạc, tải xuống, nền, màn hình khóa và mini-player chỉ âm thanh nằm ngoài capability của luồng này. [YouTube player](https://developers.google.com/youtube/iframe_api_reference) · [Yêu cầu tối thiểu](https://developers.google.com/youtube/terms/required-minimum-functionality)

Luồng **nhạc cục bộ và audio trực tiếp được cấp phép** đi qua ExoPlayer + MediaSessionService. UI và notification nhận cùng trạng thái từ MediaController. Service sở hữu queue, playback position và audio focus, xử lý tai nghe rút, route thay đổi và khôi phục. Mini Player, seek, shuffle, repeat, khóa màn hình và sleep timer có thể triển khai tại đây theo capability. Khi chuyển từ native sang video, pause native trước và lưu vị trí. Khi đổi qua nội dung native, dừng video. [Media3 session](https://developer.android.com/media/media3/session/background-playback)

## Hợp đồng và dữ liệu

| Thành phần | Trách nhiệm |
|---|---|
| `SearchProvider` | `SearchRequest(query, market, kinds, cursor)` → `SearchPage(items, nextCursor)`. Cursor do provider định nghĩa, bộ lọc loại chỉ hiển thị khi hỗ trợ. |
| `MetadataProvider` | Bổ sung metadata theo `TrackKey`. Ví dụ YouTube dùng `videos.list` để lấy duration, embed và giới hạn vùng, `snippet.channelTitle` là tên kênh. Đọc tag MediaStore hoặc SAF khi có quyền. |
| `PlaybackResolver` | Trả `YouTubeVideo(videoId)`, `NativeAudio(contentUri/streamUri)`, `External(link)` hoặc `Unavailable(reason)`. URL stream tạm được resolve khi chọn phát, kiểm lại quyền và vùng. |
| `PlaybackController` | Cung cấp thao tác và trạng thái có capability, điều phối player active. Mỗi thay đổi UI bindings đi qua một nguồn trạng thái. |
| `LocalMusicProvider` | SAF và lưu URI permission khi thật sự cần mở lại. MediaStore mặc định dùng quyền `READ_MEDIA_AUDIO` trên API 33+, quyền tương ứng trên API cũ. Hỗ trợ quyền bị thu hồi và tệp bị xóa. |
| `LyricsProvider` | Match title/artist/duration, ưu tiên file LRC người dùng có quyền, giữ offset và nguồn. LRCLIB chỉ mở khi đã chốt quyền hiển thị và coverage. |
| `MusicRepository` | Chuyển DTO nguồn thành model, hủy request lỗi thời, thu thập kết quả và lỗi theo provider. Giữ track của các nguồn độc lập trong bản đầu. |

`TrackKey(providerId, trackId)` là khóa ghép, cũng dùng cho yêu thích, lịch sử, playlist và current queue item. SAF dùng ID tài liệu gắn với authority/volume hoặc định danh nội bộ có ánh xạ URI được cấp quyền. MediaStore giữ volume + ID, có chiến lược rescan khi item biến mất. Track gồm `title, artistOrChannel, album?, artworkUrl?, durationMs?, sourceUrl?, explicitContent?, attribution?, licenseInfo?, playbackAvailability, capabilities`. `PlaybackAvailability` gồm UNKNOWN, AVAILABLE, PREVIEW_ONLY, GEO_BLOCKED, AUTH_REQUIRED, UNAVAILABLE. Thuộc tính chưa biết dùng null/UNKNOWN, gồm explicit và duration của API chưa trả.

Capability tĩnh theo provider kết hợp capability động theo track và trạng thái hiện tại. Dùng `canSearch`, `canPlayFullTrack`, `canPlayPreview`, `canUseNativeAudioPlayer`, `canUseEmbeddedPlayer`, `canPlayInBackground`, `canSeek`, `canDownload`, `requiresAuthentication`, `requiresExternalApp`. Quyền tải mặc định tắt. Trạng thái nhúng chỉ được nâng lên từ có thể nhúng sang đang phát sau event thực tế.

Room lưu entity thư viện, playlist item có thứ tự, lịch sử và snapshot queue native. Dùng transaction khi đổi thứ tự playlist hoặc cập nhật queue + vị trí. Snapshot lưu track key và position. Không lấy URL phát làm định danh. Dữ liệu API YouTube áp dụng quy tắc lưu, làm mới, xóa và attribution theo loại API data. Tính năng lịch sử nên bắt đầu với playback native. Trước khi lưu API Data hoặc thống kê YouTube, rà soát điều khoản tương ứng. [YouTube Developer Policies](https://developers.google.com/youtube/terms/developer-policies)

## Lỗi, mạng và chi phí

| Lỗi | Hành vi |
|---|---|
| Thiếu key hoặc HTTP 401/403 do cấu hình | Báo lỗi có hành động phù hợp, không thử lại tự động. Key hạn chế API và fingerprint debug, không log. |
| Hết quota hoặc HTTP 429 | Hiển thị nguồn bị giới hạn, tôn trọng thời điểm reset hoặc Retry-After. Không đổi key để né quota. |
| Timeout, DNS, offline hoặc HTTP 5xx | Thử lại theo thao tác người dùng. Có thể dùng backoff hữu hạn với jitter cho request idempotent, không lặp khi query đã đổi. |
| Video private, xóa, chặn nhúng/vùng, IFrame 153 | Hiện lý do nếu xác định được. Cho mở trên YouTube. Với 153 kiểm tra Referer/App ID; giữ lỗi riêng với network. |
| URI hết quyền, mất file, codec lỗi | Giữ UI phản hồi, mời chọn lại hoặc chọn bài khác. Queue native ghi lỗi và cho chuyển bài có chủ đích. |

PoC gọi trực tiếp để dùng 0 đ và đơn giản. Tìm khi nhấn nút, không gọi `search.list` mỗi ký tự. Bản phát hành chỉ cân nhắc backend nhẹ khi cần bảo vệ secret hoặc quản quota tập trung. Nếu đưa key hạn chế vào APK thì vẫn trích xuất được. Không đưa client secret vào Android, giữ OAuth ở mức tối thiểu. Không yêu cầu tài khoản người nghe cho tìm công khai. Không dùng backend làm proxy stream. [Google API key guidance](https://docs.cloud.google.com/docs/authentication/api-keys-best-practices)

## Công nghệ và yêu cầu môn học

Giữ package hiện tại. Tách trong module `:app` trước khi có lý do tạo Gradle module mới.

```text
com.example.nghenhac/
  ui/{home,search,library,player,settings}
  domain/{model,repository,playback}
  data/{youtube,local,lyrics,db}
  playback/{nativeaudio,embedded}
```

| Yêu cầu giảng viên | Triển khai dự kiến |
|---|---|
| Thiết kế trực quan, XML và Java | Dùng Android Studio Layout Editor với màn hình XML, kèm màn chi tiết hoặc hàng queue được tạo bằng Java. Nộp minh chứng riêng cho cả ba cách. |
| AndroidX, Material, màn hình thân thiện | Material 3 Views, AppCompat, ViewBinding, RecyclerView, ConstraintLayout và Material toolbar. Màn Khám phá, Tìm kiếm, Thư viện, Player. Tối ưu trạng thái tải, rỗng, lỗi và dữ liệu cục bộ. |
| Options Menu, ContextMenu, SubMenu | Toolbar menu cho cài đặt/sắp xếp, ContextMenu nhấn giữ bài cho yêu thích/thêm playlist, SubMenu cho sắp xếp theo tiêu đề/nghệ sĩ/thời gian. Giữ thao tác tiếp cận được qua nút menu. |
| Navigation Bar và Intent | BottomNavigationView + Fragment cho ba tab chính. Explicit Intent sang màn Player/Settings, implicit Intent mở liên kết nguồn và SAF chọn tệp. |
| Các kiểu lập trình sự kiện | `OnClickListener`, thao tác giữ, thay đổi query theo IME, menu callbacks, Activity Result API và observer state. |
| UI/UX, animation và chức năng sáng tạo 50% | Dành thời gian cho state design, theme sáng/tối, typography, animation chuyển cảnh hoặc mở rộng mini-player, Dynamic Color/Palette theo ảnh hợp lệ và sleep timer native. Thử talkback, font scale, chuyển động giảm và điều hướng. |

ViewBinding và RecyclerView dùng cùng Java/XML. Nếu API mở rộng, Retrofit/OkHttp và JSON mapper giúp gom timeout, test parser và error mapping. Room thêm khi bắt đầu playlist/history. Chọn một image loader cho artwork và dùng cache theo điều khoản. Chỉ thêm Lottie/MotionLayout hoặc WorkManager khi có tính năng cần. 

## Quyết định cần chốt

1. Xác nhận video hiển thị cho hit online và player nền cho thư viện cục bộ phù hợp yêu cầu giảng viên.
2. Chạy tìm kiếm YouTube bằng key giới hạn ở Việt Nam, thử vài hit Việt Nam/quốc tế trên máy thật, đo thời gian và kiểm tra trạng thái video không nhúng được.
3. Đặt tiêu chí chọn thêm Audius dựa trên artwork, quyền stream và chất lượng tuyển tập indie. Nếu phạm vi nhỏ, giữ hai nguồn.
4. Ưu tiên Media3 cục bộ và bài thực hành UI. Chọn tối đa hai chức năng sáng tạo cho bản đầu, sau đó mới tính lyric/metadata ngoài.
