# KLock — Màn hình chờ Lịch Glass & Lịch Âm Việt Nam

Ứng dụng Android (minSdk 26 / Android 8.0+) kết hợp màn hình chờ kính mờ xếp lớp (Pinterest Glass) đồng bộ Google Calendar với giao diện bên trong phong cách Aurora (Sáng / Tối / Hệ thống).

## Tính năng chính (v1.1.0)
- **Màn hình chờ kính mờ & Loang màu ảnh nền**: Bộ 3 ảnh nền vuốt trái/phải ngay trên màn chờ, tự động trích xuất màu chủ đạo để loang mềm xuống thẻ lịch kính bên dưới.
- **Biểu tượng hoạt động thật trên ảnh nền**:
  - **Thời tiết (Open-Meteo)**: Dữ liệu nhiệt độ, cảm giác, độ ẩm, gió, chỉ số UV và dự báo theo giờ. Chạm để xem chi tiết, đổi TP.HCM / Hà Nội / Đà Nẵng hoặc dùng GPS.
  - **Vòng tròn Pin trực tiếp**: Đọc mức pin, trạng thái sạc, nhiệt độ và điện áp thực tế (`ACTION_BATTERY_CHANGED`). Chạm để mở Cài đặt Pin hệ thống.
  - **Mặt trời Mọc / Lặn (NOAA + Open-Meteo)**: Tự chuyển `LẶN` / `MỌC` theo thời gian thực. Chạm để xem biểu đồ vòng cung Mặt trời.
  - **Ngày & Đồng hồ**: Chạm vào ngày để xem lịch hôm nay; chạm vào đồng hồ để xem giờ chạy giây & mở Báo thức.
- **Đồng bộ Google Calendar**: Đọc trực tiếp qua `CalendarContract` + `ContentObserver`, hiển thị thẻ sự kiện trên lưới tháng, chạm vào ngày để mở popup kính mờ (đã loại bỏ thanh 06:00–24:00).
- **Tránh vân tay dưới màn hình (FOD)**: Tùy chỉnh độ cao vùng tránh vân tay (`80–180dp`) + nút chạm vân tay & vuốt lên mở khóa qua `KeyguardManager.requestDismissKeyguard`.
- **Sửa lỗi nguồn trên Xiaomi HyperOS**: Gỡ cờ `turnScreenOn` và ngừng khởi chạy activity khi `ACTION_SCREEN_OFF` để tắt màn hình bình thường không bị tự bật lại.
- **Giao diện bên trong App (Aurora)**: 4 tab nổi (**Hôm nay**, **Lịch Âm**, **Hình nền**, **Hệ thống**), hỗ trợ **Sáng / Tối / Hệ thống** độc lập hoàn toàn với màn hình chờ.
- **Widget màn hình chính**: Lịch Dương & Âm lịch Việt Nam (thuật toán Hồ Ngọc Đức), chuyển tháng/năm nhanh.

## Tương thích
- Hỗ trợ mọi thiết bị **Android 8.0 (Oreo) trở lên**: Samsung, Pixel, OPPO, Vivo, Realme, OnePlus, Xiaomi...
- Riêng **Xiaomi HyperOS / MIUI** có thêm nút mở nhanh **Quyền khác (Hiển thị trên màn hình khóa)** và **Tự khởi chạy** trong tab **Hệ thống**.

## Build
```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease
```
(Hoặc `gradle testDebugUnitTest assembleDebug assembleRelease --no-daemon` nếu dùng Gradle hệ thống.)
