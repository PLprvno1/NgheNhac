# Kiến trúc TASK 01

## Package

| Package | Trách nhiệm |
|---|---|
| `app` | `MusicApplication` khởi tạo Room, repository, provider và kết nối playback bằng Application Context. |
| `domain.model`, `domain.playback` | `TrackKey`, `MusicTrack`, nguồn, tình trạng và capability. `PlaybackResolver` chọn native, IFrame hoặc Intent. |
| `data.youtube` | Data API v3, header giới hạn Android, phân trang, batch metadata và đồng ý chính sách. |
| `data.local`, `data.database`, `data.repository` | MediaStore, import SAF, metadata, Room và phân tuyến yêu cầu tìm kiếm. |
| `ui` | Fragment, ViewBinding, RecyclerView, trạng thái hiển thị, Activity cài đặt và trình phát audio. |
| `playback.nativeaudio`, `playback.youtube` | MediaSessionService sở hữu ExoPlayer, MediaController quan sát/lệnh và Activity IFrame. |

```mermaid
flowchart LR
  Search["SearchFragment"] --> VM["SearchViewModel"]
  VM --> Repository["MusicRepository"]
  Repository --> API["YouTube Data API v3"]
  Repository --> Local["MediaStore / SAF"]
  Repository --> DB["Room"]
  Library["Home / Library / Favorites"] --> LVM["LibraryViewModel"] --> Repository
  Search --> Route["PlaybackResolver"]
  Route --> IF["IFrame foreground"]
  Route --> Ext["Intent YouTube"]
  Route --> Controller["MediaController"]
  Library --> Controller
  Audio["AudioPlayerActivity"] --> Controller
  Controller --> Service["MediaSessionService + ExoPlayer"]
  IF --> Gate["Tạm dừng và khóa lệnh phát native khi foreground"]
  Gate --> Service
```

Search giữ nguồn, từ khóa đã gửi, dữ liệu và cursor trong ViewModel của MainActivity. Spinner chọn YouTube, nhạc thiết bị hoặc fixture đã gắn nhãn. Nhấn Search hoặc IME mới gửi yêu cầu. Request cũ được hủy khi người dùng đổi truy vấn hay nguồn, callback cũ bị bỏ qua. Retry do người dùng kích hoạt, load more dùng cursor cũ và loại trùng theo TrackKey. Các tab dùng một Fragment mỗi tab, ẩn và hiện Fragment với fade, ViewModel giữ trạng thái khi đổi tab hoặc xoay màn hình. Sau khi rời process, người dùng có thể tìm lại bằng thao tác rõ ràng.

YouTube hiển thị branding và native controls của IFrame trong Activity riêng. Khi không nhúng được theo metadata, mở URL công khai bằng Intent. Activity dỡ WebView page khi mất foreground. Khi mở IFrame, cổng playback trong process tạm dừng ExoPlayer và MediaSession từ chối lệnh phát. Đóng IFrame nhả cổng, audio vẫn pause đến khi người dùng chủ động phát.

Audio native dùng một ExoPlayer trong MediaSessionService với audio focus, xử lý tai nghe rút và foreground service type mediaPlayback. UI attach MediaController khi vào STARTED, release theo số UI clients. Queue là danh sách cục bộ đang hiển thị khi bấm chọn bài. Tiến trình và trạng thái phát đến từ cùng controller ở Mini Player và AudioPlayerActivity. Notification chuyển control về cùng session.

Room lưu các tệp đã nhập, favorite, gần đây và khung playlist cục bộ. SAF lưu quyền URI chỉ đọc. MediaStore chỉ yêu cầu quyền audio tương ứng SDK. File SAF hết quyền hoặc mất tệp bị bỏ qua khi tải Thư viện, playback báo lỗi nếu URI đang được giữ trong queue hoặc favorite. Metadata thiếu hiển thị placeholder, artwork được đọc bất đồng bộ từ thumbnail YouTube hoặc ảnh nhúng trong file. Phân biệt tên kênh và nghệ sĩ. Không sao chép tệp âm thanh.

TASK 02 có thể phát triển Design System trong View/XML, nâng cấp Mini/Full Player, tách state điều hướng chi tiết và xây CRUD playlist trên schema hiện tại. [MediaSessionService](https://developer.android.com/media/media3/session/background-playback) · [Chính sách dữ liệu YouTube](https://developers.google.com/youtube/terms/developer-policies)
