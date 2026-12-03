# Kiến trúc dữ liệu

Nguồn đối chiếu: `app/schemas/com.example.nghenhac.data.database.MusicDatabase/3.json` (schema Room đã export), các `*Entity.java`, `LibraryDao.java`, `DownloadDao.java`, `MusicDatabase.java`.

## 1. Room database – schema version 3

`@Database(version = 3, exportSchema = true)`. Có 9 bảng, 2 DAO: `LibraryDao` (56 phương thức: track, yêu thích, playlist, lịch sử, event, link, thống kê) và `DownloadDao` (`insert`, `update`, `delete`, `byId`, `bySource`, `observe`, `completed`, `interrupted`, `reconcilable`).

Migration: `MIGRATION_1_2` (thêm mô tả/ảnh bìa playlist, `entryId`, bảng `playlist_covers`, `listening_events`, `saved_links`) và `MIGRATION_2_3` (bảng `download_tasks`). **Không dùng `fallbackToDestructiveMigration`.**

```mermaid
erDiagram
  local_tracks ||--o| favorites : "trackKey (CASCADE)"
  local_tracks ||--o| listening_history : "trackKey (CASCADE)"
  local_tracks ||--o{ listening_events : "trackKey (CASCADE)"
  local_tracks ||--o{ playlist_tracks : "trackKey (CASCADE)"
  playlists ||--o{ playlist_tracks : "playlistId (CASCADE)"
  playlists ||--o| playlist_covers : "playlistId (CASCADE)"
  local_tracks {
    TEXT trackKey PK
    TEXT uri
    TEXT title
    TEXT artist
    TEXT album
    TEXT artwork
    INTEGER durationMs
    INTEGER imported
  }
  favorites { TEXT trackKey PK "FK" INTEGER addedAt }
  playlists {
    INTEGER id PK
    TEXT name
    INTEGER createdAt
    TEXT description
    INTEGER updatedAt
    INTEGER coverRevision
  }
  playlist_tracks {
    INTEGER playlistId PK "FK"
    INTEGER position PK
    TEXT trackKey "FK"
    TEXT entryId "UNIQUE"
    INTEGER addedAt
  }
  playlist_covers { INTEGER playlistId PK "FK" BLOB jpeg }
  listening_history { TEXT trackKey PK "FK" INTEGER playedAt }
  listening_events {
    TEXT id PK
    TEXT trackKey "FK"
    TEXT queueId
    INTEGER startedAt
    INTEGER checkpointAt
    INTEGER endedAt
    INTEGER listenedMs
    INTEGER durationMs
    INTEGER completed
    INTEGER qualified
    TEXT endReason
  }
  saved_links {
    TEXT source PK
    TEXT locator PK
    TEXT label
    TEXT kind
    INTEGER savedAt
    INTEGER expiresAt
  }
  download_tasks {
    TEXT id PK
    TEXT sourceKey "UNIQUE"
    TEXT url
    TEXT title
    TEXT state
    TEXT localUri
    TEXT trackKey
  }
```

## 2. Chi tiết từng bảng

Chú thích: `?` = cho phép NULL; mọi cột khác `NOT NULL`. Boolean lưu dạng `INTEGER` 0/1.

| Bảng | Cột (kiểu) | Khoá / chỉ mục | Ý nghĩa |
|---|---|---|---|
| `local_tracks` | `trackKey` TEXT, `uri` TEXT, `title` TEXT, `artist` TEXT?, `album` TEXT?, `artwork` TEXT?, `durationMs` INTEGER?, `imported` INTEGER | PK `trackKey` | Metadata của mọi bài được tham chiếu (Local, SoundCloud, YouTube). `imported=1`: file nhập qua SAF. |
| `favorites` | `trackKey` TEXT, `addedAt` INTEGER | PK + FK → `local_tracks` (CASCADE) | Yêu thích. |
| `playlists` | `id` INTEGER (autoGenerate), `name` TEXT, `createdAt` INTEGER, `description` TEXT?, `updatedAt` INTEGER?, `coverRevision` INTEGER? | PK `id` | Playlist người dùng. |
| `playlist_tracks` | `playlistId` INTEGER, `position` INTEGER, `trackKey` TEXT, `entryId` TEXT (mặc định `''`), `addedAt` INTEGER? | PK (`playlistId`,`position`); FK → `playlists`, `local_tracks` (CASCADE); index `trackKey`; UNIQUE `entryId` | Thứ tự bài; `entryId` cho phép một bài xuất hiện nhiều lần. |
| `playlist_covers` | `playlistId` INTEGER, `jpeg` BLOB | PK + FK → `playlists` (CASCADE) | Ảnh bìa tự chọn. |
| `listening_history` | `trackKey` TEXT, `playedAt` INTEGER | PK + FK; index `playedAt` | Lần phát gần nhất của mỗi bài. |
| `listening_events` | `id` TEXT (UUID), `trackKey`, `queueId`, `startedAt`, `checkpointAt`, `endedAt`?, `listenedMs`, `durationMs`?, `completed`, `qualified`, `endReason`? | PK `id`; FK → `local_tracks`; index `trackKey`, `startedAt` | Từng phiên nghe, dùng cho Stats, Recommendation và Wrapped. `qualified` = nghe ≥ 30 s hoặc nghe hết bài ngắn. |
| `saved_links` | `source` TEXT, `locator` TEXT, `label` TEXT, `kind` TEXT (`TRACK`/`PLAYLIST`/`VIDEO`), `savedAt` INTEGER, `expiresAt` INTEGER? | PK (`source`,`locator`) | Link YouTube/SoundCloud đã lưu; link hết hạn bị `pruneLinks`. |
| `download_tasks` | `id` TEXT (UUID), `sourceKey` TEXT, `url` TEXT, `title` TEXT, `state` TEXT, `artist`?, `album`?, `localUri`?, `trackKey`?, `mime`?, `failure`?, `bytes`, `total`, `createdAt`, `completedAt`, `durationMs`, `attempts` (INTEGER) | PK `id`; UNIQUE `sourceKey` | Bản ghi tải. `sourceKey` = identity nguồn (`SOUNDCLOUD:<permalink>`, `YTDLP_YOUTUBE:<id>`, `DIRECT:<sha256>`); `localUri`/`trackKey` = file kết quả `LOCAL:content://…`. |

## 3. Database theo không gian dữ liệu

| Không gian | File DB | Nội dung |
|---|---|---|
| **Khách** (`AccountScope.GUEST`, id `guest`) | `nghenhac.db` (file gốc) | Dữ liệu cá nhân của Khách **và** dữ liệu dùng chung. |
| **Tài khoản Firebase** | `nghenhac_u_<20 hex>.db` | Dữ liệu cá nhân của tài khoản. `<hex>` = 10 byte đầu SHA-256(UID), nên tên file không chứa UID. |

- Cùng schema v3, cùng migration. `MusicApplication.openScope()` mở DB của không gian, cache trong `accountDatabases` và **không đóng** (tránh đóng DB khi worker còn dùng).
- **Dữ liệu dùng chung** (luôn ở `app.sharedDatabase`):
  - `download_tasks`: bản tải không bị tải lại khi đổi tài khoản;
  - `local_tracks` có `imported=1`: nhạc nhập qua SAF.
- **Dữ liệu cá nhân** (DB của không gian đang mở): `favorites`, `playlists`, `playlist_tracks`, `playlist_covers`, `listening_history`, `listening_events`, `saved_links` và metadata `local_tracks` mà chúng tham chiếu.
- Cách ly mang tính cấu trúc: mọi DAO/LiveData chỉ thấy DB đang mở, không cần cột `ownerId`.

## 4. SharedPreferences và thư mục

| Tên | Phạm vi | Nội dung |
|---|---|---|
| `account_session` | Chung | `mode` (`guest`/`firebase`), `uid`. Không lưu mật khẩu/token. |
| `appearance`, `local_equalizer`, `favorite_filters`, `library_filters`, `privacy`, `download_notifications` | Chung | Theme, EQ, bộ lọc giao diện, đồng ý điều khoản, thông báo tải. |
| `search_history` | Theo không gian (`…__<scopeId>` với tài khoản) | Từ khoá tìm kiếm. |
| `native_playback` | Theo không gian | `PlaybackSnapshot`: queue, vị trí, shuffle/repeat. |
| `personalization` | Theo không gian | Cấu hình gợi ý, bài bị loại trừ. |
| `guest_import` | Theo tài khoản | Ánh xạ playlist Khách → tài khoản (idempotent). |

Thư mục:

| Đường dẫn | Nội dung |
|---|---|
| `files/lyrics` (Khách), `files/accounts/<scopeId>/lyrics` | Lời bài hát LRC và offset, theo không gian. |
| `files/download-artwork/<taskId>` | Ảnh bìa cho bản tải không có ảnh nhúng. |
| `files/download-attribution/` | Thông tin ghi công/nguồn của bản tải trực tiếp. |
| `cache/downloads` | File tạm khi đang tải hoặc chuyển đổi. |
| MediaStore `Music/NgheNhac/` | MP3 đã tải. API < 29 dùng `getExternalFilesDir(MUSIC)/NgheNhac` + `FileProvider`. |
| `files/chaquopy` | Runtime Python (chỉ Demo). |

## 5. Định danh: TrackKey, mediaId, origin identity

- **`TrackKey`** = `MusicSource` + id, lưu dạng `storageKey()` = `"<SOURCE>:<id>"`:
  - `LOCAL:content://media/external/audio/media/182`;
  - `SOUNDCLOUD:https://soundcloud.com/<user>/<slug>` (permalink chuẩn hoá bởi `SoundCloudIdentity`: https, lower-case, bỏ query/tracking);
  - `YOUTUBE:<videoId>`.
- **`MediaItem.mediaId`** là vị trí trong queue (duy nhất trong queue). `QueueMedia.identity` là bản thu/file theo nguồn; `QueueMedia.trackKey` dùng cho thao tác thư viện.
- **Origin identity:** file tải từ SoundCloud là `LOCAL:content://…`. Liên kết tới bài gốc nằm ở `download_tasks.sourceKey` (`QueueMedia.downloadOrigin`). App không bao giờ ghép hai bài theo tiêu đề hoặc nghệ sĩ.

## 6. Bảo toàn dữ liệu và Guest Import

- Mọi thay đổi schema đi qua migration có kiểm thử (`Task06MigrationTest`, `Task07AMigrationTest`).
- Ghi DB chạy trên `libraryWorker` (một luồng). Thao tác nhiều bước dùng `@Transaction`.
- Snapshot ghi bằng `snapshotWorker` và giữ đúng store của không gian lúc enqueue.
- **`GuestImport.run()`** (chỉ khi người dùng xác nhận):
  - Chỉ đọc DB Khách và ghi trong một transaction của DB tài khoản.
  - Favorites, Links, Events dùng `INSERT … IGNORE` theo khoá chính. History giữ `playedAt` lớn nhất.
  - Playlist được sao chép một lần, ánh xạ lưu trong `guest_import`; trùng tên thì thêm " (Khách)"; lần sau chỉ nối bài còn thiếu.
  - Dữ liệu Khách không bao giờ bị sửa hay xoá.
