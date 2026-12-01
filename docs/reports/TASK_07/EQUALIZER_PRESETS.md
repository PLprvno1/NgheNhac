# Preset Equalizer

Các mẫu gain dB của NgheNhac dùng mốc 60, 230, 910, 3600 và 14000 Hz.

| Preset | 60 Hz | 230 Hz | 910 Hz | 3,6 kHz | 14 kHz |
|---|---:|---:|---:|---:|---:|
| Flat | 0 | 0 | 0 | 0 | 0 |
| Bass Boost | 6 | 4 | 0 | −1 | 1 |
| Pop | −1 | 2 | 4 | 2 | −1 |
| Rock | 5 | 2 | −2 | 2 | 5 |
| EDM | 6 | 3 | −1 | 3 | 5 |
| Acoustic | 3 | 2 | 0 | 2 | 3 |
| Vocal | −2 | 1 | 5 | 3 | 0 |
| Classical | 3 | 1 | 0 | 2 | 4 |

Nội suy tuyến tính trên trục log tần số giữa hai mốc. Ngoài hai mốc biên dùng gain gần nhất. Clamp theo dải mB thực mà thiết bị báo. Slider chỉnh band chuyển sang Tùy chỉnh và lưu các cặp tần số/gain đọc lại từ Android. SharedPreferences lưu bật/tắt, tên preset và cặp mốc tùy chỉnh để áp dụng lại khi session sẵn sàng. Khôi phục mặc định chọn Flat và tắt hiệu ứng. Đồ thị mô tả cấu hình band thực tế, chưa đo đáp tuyến đầu ra.
