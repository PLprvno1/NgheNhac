# Thành phần Android
| Thành phần | Vai trò và thay đổi TASK09 |
|---|---|
| MainActivity |Launcher duy nhất, BottomNav, Mini; thêm landscape strip và fade nhẹ |
| Home/Search/Library/Favorites Fragments |Giao diện native; giữ ViewModel/repository, explicit network search |
| AudioPlayerActivity |Local Full Player, typography/state bind; không sở hữu ExoPlayer mới |
| AudioPlaybackService |MediaSessionService/foreground mediaPlayback; giữ nguyên source |
| NativePlayback |Controller/queue/snapshot; giữ nguyên source |
| YouTubePlayerActivity |Official visible IFrame, foreground video; layout title nhẹ |
| SoundCloudPlayerActivity |Visible Widget, debug only; đổi native shell/time/icon bind, không sửa JS/protocol engine |
| SoundCloudDiscoveryActivity |Native discovery/search/share destination hiện có |
| SoundCloudShareActivity |Exported ACTION_SEND text/plain bridge cho public links, noHistory; giữ validation |
| PlaylistDetail/History/Stats/Personalization/Wrapped |Room-backed nghiệp vụ; chỉ polish typography/resources/rows ở phần liên quan |
| Queue/Lyrics/EQ/Visualizer Activities |Giữ nghiệp vụ, drag handle cải thiện semantics |
| DownloadManager/OfflineMusic |Giao diện tác vụ/scanner/import/offline hiện có |
| TransferService |Foreground dataSync chuyển đổi/tải; source nguyên trạng |
| AboutActivity |Mới, internal exported=false |
| SettingsActivity |Nhóm chức năng và navigation thật |
| DeveloperToolsActivity |Mới, debug only/internal |
| StreamingPocActivity |Debug cũ, không launcher, giữ tương thích kiểm thử |
| FileProvider |Chia sẻ file theo quyền URI hiện có; không đổi authority/path |

Không thêm service/receiver/provider nền. Permissions không đổi: media read (legacy max32), notification, foreground media/dataSync, network, wakelock, RECORD_AUDIO cho visualizer. Không tự cấp quyền ngoài smoke Emulator đã có.

Room schema3 giữ nguyên; không migration/destructive fallback mới. Media3 1.11.1 và một ExoPlayer trong service như trước. Native LAME hai ABI giữ nguyên binary. Runtime app không cần script Python/adb/PC; chúng chỉ là dụng cụ kiểm thử ngoài repo, không đóng gói APK.
