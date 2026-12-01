# Kiến trúc đề xuất

Luồng: Room Listening Events + Favorites → PersonalizationModel → RecommendationEngine → Home/Smart Playlist → snapshot → NativePlayback hiện có.

PersonalizationModel là AndroidViewModel, dùng MusicApplication.libraryWorker. Đọc MusicRepository.localTracks() đã gộp MediaStore, SAF và nhạc tải; kiểm tra isReadable() lần nữa trước khi xếp hạng. Không tạo repository hoặc database thứ hai. Các query lịch sử dùng LibraryDao.statsRows(); bổ sung favoriteKeys() để đọc Favorite trên worker.

Room observer theo dõi listening_events, favorites, local_tracks, download_tasks. Thay đổi nghe được gom tối đa khoảng 15 giây, thay đổi khác khoảng 400 ms; không subscribe playback position để đọc DB. Khi vào lại màn, refresh ngay. Worker generation loại kết quả cũ; chỉ kết quả còn hiệu lực mới cập nhật LiveData và cache preferences trên main thread.

Cache Daily Mix chỉ lưu thứ tự TrackKey, ngày/múi giờ, dấu cấu hình Favorite/exclusion và tổng thời gian để phát hiện lịch sử bị xóa. Không lưu bản sao event. Giảm tổng nghe làm mất hiệu lực thứ tự cũ; kết quả mới dùng dữ liệu Room còn lại. onCleared hủy callback và gỡ observer.

Điểm, thống kê và tổng hợp ngày tính trên worker. Giao diện chỉ bind kết quả. Không phát nhạc khi chỉ mở Home, Wrapped hoặc làm mới đề xuất.
