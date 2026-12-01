# QuickQR Android (Kotlin + Jetpack Compose)

Ứng dụng Android native mở dưới dạng **cửa sổ popup nổi ở giữa màn hình** (nền trong suốt, đè lên ứng dụng đang dùng), hỗ trợ 60+ ngân hàng VietQR/NAPAS và Ví MoMo (cả VietQR `971025` lẫn MoMo nội bộ `2|99|`).

## Cách build file `.apk` bằng GitHub Actions (không cần cài Android Studio)

1. Push thư mục repo này lên GitHub (có thể dùng `gh repo create`).
2. Vào tab **Actions** trên GitHub → workflow **Build Android APK** sẽ tự chạy (hoặc bấm **Run workflow**).
3. Tải artifact **`QuickQR-debug-apk`** (`app-debug.apk` đã ký debug sẵn) và cài trực tiếp lên điện thoại Android.

## Cách gắn vào Samsung Modes & Routines

1. Mở **Cài đặt** → **Chế độ và Lịch trình** → **Lịch trình** → bấm `+`.
2. **Nếu (If):** chọn *Nhấn 2 lần nút cạnh*, *Widget màn hình chờ*, *Thẻ NFC*...
3. **Thì (Then):** chọn **Ứng dụng** → **Mở ứng dụng** → **QuickQR**.
4. Ngoài ra có thể kéo ô **QuickQR** vào bảng **Cài đặt nhanh (Quick Panel)** để bật popup từ bất kỳ đâu.
