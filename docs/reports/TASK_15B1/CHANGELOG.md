# Thay đổi TASK 15B.1

- `MusicTrack.java`, `DownloadRepository.java`: truyền khóa nguồn SoundCloud từ hàng tải vào đối tượng phát local. Giữ URI và khóa của file tải.
- `QueueMedia.java`, `PlaybackSnapshot.java`: lưu provenance riêng cho từng trường chữ, bảo toàn metadata đã có, kiểm tra ID resolver mâu thuẫn và phục hồi liên kết nguồn của file tải với trường snapshot tùy chọn.
- `SoundCloudNativeLauncher.java`, `SoundCloudDiscoveryActivity.java`, `Ui.java`, `SearchFragment.java`: chuyển metadata Search vào queue và hủy lần mở cũ khi có lựa chọn, nguồn hoặc truy vấn mới.
- `Task15B1IdentityTest.java`: kiểm tra riêng trường hợp chỉ thiếu một trường metadata, ID mâu thuẫn, file tải và file độc lập.
- Workspace đã có `MusicSource.SOUNDCLOUD`, `SoundCloudIdentity`, nhánh snapshot/queue SoundCloud và các ca nền của TASK 15B.1 khi bắt đầu. Các phần đó được kiểm tra cùng các sửa đổi trong lượt này.
