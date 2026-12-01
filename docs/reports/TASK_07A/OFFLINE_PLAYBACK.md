# Nghe offline

`DownloadRepository` chuyển bản đã xác nhận thành `MusicTrack` cục bộ. `MusicRepository` hợp nhất MediaStore, bản quản lý và SAF. Nhạc đã tải mở `NativePlayback` và `AudioPlayerActivity` trên cùng MediaSession. Sự kiện phát dùng TrackKey cục bộ như nhạc thiết bị, kể cả thống kê, lyrics nhập tay, artwork nhúng và queue. Khi chuyển từ màn online sang offline, lifecycle nguồn nhúng nhường playback owner về local.

Hoàn thành download không tự phát nhạc. Nhà cung cấp online giữ IFrame và Widget chính thức. Tải tệp và phát offline hoạt động độc lập với Tavily và YouTube Data API. Content URI thực cho phép nghe khi Android không có mạng mặc định. [Media3 background playback](https://developer.android.com/media/media3/session/background-playback)

