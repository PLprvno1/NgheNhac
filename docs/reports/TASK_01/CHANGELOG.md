# Thay đổi TASK 01

## Mã nguồn và cấu hình

| Tệp hoặc nhóm | Thay đổi |
|---|---|
| `MainActivity.java`, `layout/activity_main.xml` | Bộ khung app có MaterialToolbar, BottomNavigationView, FragmentContainerView, mini audio cơ bản, Options Menu và SubMenu. |
| `ui/{home,search,library,favorites,player,settings}` | Bốn Fragment, SearchViewModel và LibraryViewModel, AudioPlayerActivity và SettingsActivity. |
| `ui/TrackAdapter.java`, `ui/Ui.java` | RecyclerView dùng chung với hàng MaterialCardView. XML hỗ trợ Preview, Java tạo ContextMenu theo bài. Tải ảnh bất đồng bộ và fallback vector. |
| `domain/{model,playback}`, `app/MusicApplication.java` | Khóa theo nguồn, metadata nullable, capability per track, định tuyến player và dependency wiring. |
| `data/local`, `data/repository`, `data/database` | Quét MediaStore, SAF với quyền đọc giữ lâu dài, phát hiện URI mất quyền hoặc tệp mất. Room schema 1, favorite, lịch sử cục bộ và khung playlist. |
| `playback/nativeaudio` | Một ExoPlayer owned by MediaSessionService, MediaController, queue local, seek và trạng thái dùng chung. |
| `data/youtube/{YouTubeSearch,YouTubeApiError,YouTubePrivacy,YouTubeMusicProvider}` | Di chuyển HTTP client, xử lý lỗi, consent từ package gốc. Provider ánh xạ DTO sang MusicTrack. Header Android, tham số VN và metadata batch tiếp tục dùng logic đã kiểm chứng. |
| `playback/youtube/YouTubePlayerActivity.java` | Di chuyển Activity IFrame từ package gốc, gắn điều phối để tạm dừng native. Trang HTML và layout IFrame tiếp tục dùng asset và player chính thức. |
| `res/layout`, `res/menu`, `res/drawable`, `res/values` | Layout, resource tiếng Việt, vector icons, menu và kích thước cơ bản. |
| `AndroidManifest.xml`, `app/build.gradle.kts`, `gradle/libs.versions.toml` | Khai báo Application, Activity, service và quyền cần thiết. Bật ViewBinding và Room schema export. |
| `app/schemas`, `TrackKeyTest.java`, `YouTubeLiveSmokeTest.java`, `YouTubeApiErrorTest.java` | Schema export, unit test khóa/capability, cập nhật import và smoke test opt-in cho bộ khung. |

## Dependency bổ sung

| Dependency | Phiên bản | Mục đích |
|---|---|---|
| AndroidX Lifecycle ViewModel và LiveData | 2.10.0 | Giữ state và quan sát Room/MediaController trong Java. |
| AndroidX Fragment | 1.8.9 | Điều hướng bốn tab và vòng đời view. |
| AndroidX RecyclerView | 1.4.0 | Render danh sách tìm kiếm, thư viện, gần đây và yêu thích. |
| Room runtime/compiler | 2.8.4 | SQLite/DAO, transaction và LiveData. Compile bằng Java annotationProcessor. |
| Media3 ExoPlayer và Session | 1.11.1 | Playback, audio focus, MediaSessionService, notification và MediaController. |

ViewBinding dùng AGP hiện tại. Material 1.14.0 và ConstraintLayout 2.2.2 đã có. Ảnh dùng loader Java bất đồng bộ. `:app:checkDebugAarMetadata` hoàn thành với các dependency trên. Ký debug và cấu hình key LAB tiếp tục dùng thiết lập của TASK 00B.

Đã sửa lỗi build ban đầu do style Material3 và import MediaMetadata, đồng thời hợp nhất tệp xuất hiện qua cả MediaStore và SAF khi xác định được cùng tệp. Khung playlist có schema và đọc danh sách thật. CRUD playlist, queue editor và Design System là phần việc sau TASK 01.
