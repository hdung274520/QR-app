# QuickQR Android (Kotlin · One UI & Material 3 Expressive)

Ứng dụng Android native tạo mã chuyển khoản **VietQR (NAPAS 247)** cho 60+ ngân hàng Việt Nam và **Ví MoMo** (hỗ trợ cả VietQR `971025` lẫn MoMo nội bộ `2|99|`), mở dưới dạng **cửa sổ popup nổi làm mờ nền phía sau** ở chính giữa màn hình.

## Tính năng chính

- **Cửa sổ popup nổi (`MainActivity`):** Nền mờ blur (`FLAG_BLUR_BEHIND` trên Android 12+ / One UI), đè lên ứng dụng đang dùng; chạm ra ngoài để đóng.
- **One UI & Material 3 Expressive:** Hỗ trợ **Light / Dark Mode** tự động, bo góc `28dp`, nút pill, hiệu ứng chuyển bước mượt mà, giữ nền trắng an toàn cho khung mã QR khi quét ban đêm.
- **Quản lý nhiều tài khoản (`ManageAccountsActivity`):** Lưu nhiều STK ngân hàng & ví MoMo cục bộ trên máy, tìm kiếm theo tên/mã/BIN.
- **Tích hợp Samsung:** Gắn trực tiếp vào **Samsung Modes & Routines** (Nút cạnh, Widget, NFC) hoặc mở từ **Quick Settings Tile** trên thanh kéo nhanh.

## Build file `.apk` bằng GitHub Actions

1. Push repo lên GitHub (`gh repo create` hoặc `git push`).
2. Vào tab **Actions** → chạy workflow **Build Android APK** ([android-apk.yml](.github/workflows/android-apk.yml)).
3. Tải artifact **`QuickQR-debug-apk`** (`app-debug.apk`) và cài lên điện thoại Android.
