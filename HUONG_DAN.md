# Mi Tool VN – Hướng dẫn build và sử dụng

## A. Build ra file APK (làm trên máy tính)

1. Tải và cài **Android Studio** (bản mới nhất): https://developer.android.com/studio
2. Giải nén file zip này, mở Android Studio → **Open** → chọn thư mục `MiToolVN`.
3. Chờ Android Studio tải thư viện (**Gradle Sync**), lần đầu mất 5–15 phút, cần có mạng.
   - Nếu được hỏi tải Gradle/JDK/SDK thì bấm đồng ý.
4. Menu **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
5. Xong, bấm **locate** ở góc dưới. File nằm tại:
   `app/build/outputs/apk/debug/app-debug.apk`
6. Gửi file APK sang điện thoại (Zalo, cáp, Drive…) rồi cài. Nếu máy hỏi "Cài từ nguồn không xác định" thì cho phép.

### Nếu Gradle Sync báo lỗi thư viện
Mở `app/build.gradle.kts`, xem dòng `libadb-android`. Nếu báo không tìm thấy phiên bản
`3.0.0`, thử đổi sang `2.0.0`. Chụp màn hình lỗi gửi lại để được sửa nhanh nhất.

## B. Cách dùng trên điện thoại Xiaomi HyperOS

1. Bật **Wi‑Fi** (bắt buộc, không cần có mạng internet).
2. Mở Mi Tool VN → **1. Bật nhà phát triển** → bấm 7 lần vào "Phiên bản HyperOS".
3. **2. Ghép nối** → cho phép thông báo → app mở trang Tùy chọn nhà phát triển:
   - Bật **Gỡ lỗi không dây** → Cho phép
   - Bấm vào chữ **Gỡ lỗi không dây** → **Ghép nối thiết bị bằng mã ghép nối**
   - Kéo thanh thông báo xuống, ở thông báo Mi Tool VN bấm **Nhập mã**, gõ 6 số → gửi
   - Hiện "Ghép nối thành công" là xong (chỉ cần làm 1 lần)
4. Quay lại app, dòng trạng thái hiện **✅ Đã kết nối**. Dùng các chức năng:
   - **Việt hóa** → Chuyển sang Tiếng Việt
   - **Thông báo** → Fix thông báo chậm, sau đó khóa app trong đa nhiệm
   - **App rác** → chọn app → Tắt (có nút Khôi phục)
   - **Test máy**
5. Xong hết → **Tắt nhà phát triển & khởi động lại**. Các thay đổi vẫn giữ nguyên.

> Lần sau muốn dùng lại: bật nhà phát triển + Gỡ lỗi không dây, mở app là tự kết nối,
> không cần ghép nối lại.

## C. Tùy chỉnh

| Muốn đổi | Sửa ở đâu |
|---|---|
| Link chủ đề tiếng Việt | `Config.kt` → `THEME_URL` |
| App chọn sẵn ở Fix thông báo | `Config.kt` → `KNOWN_APPS` |
| Danh sách app rác | `Bloat.kt` |
| Màu sắc giao diện | `Ui.kt` |
| Tên app | `AndroidManifest.xml` → `android:label` |

## D. Chức năng làm gì bên dưới (lệnh ADB)

- **Việt hóa:** chạy `app_process` với quyền shell để gọi hàm đổi cấu hình hệ thống
  (`updatePersistentConfiguration`), giống khi chọn ngôn ngữ trong Cài đặt.
- **Fix thông báo** (cho mỗi app):
  - `cmd deviceidle whitelist +<app>`: bỏ tối ưu pin
  - `cmd appops set <app> RUN_IN_BACKGROUND / RUN_ANY_IN_BACKGROUND allow`: cho chạy nền
  - `cmd appops set <app> 10008 allow`: tự khởi chạy (quyền riêng của Xiaomi)
  - `pm grant <app> android.permission.POST_NOTIFICATIONS`: quyền thông báo
- **App rác:** `pm disable-user --user 0 <app>`, nếu ROM chặn thì `pm uninstall -k --user 0 <app>`.
  Khôi phục bằng `cmd package install-existing` + `pm enable`.

## E. Lưu ý
- Chỉ chạy trên Android 11 trở lên (HyperOS đều đáp ứng).
- Mỗi bản HyperOS có thể khác nhau một chút. Chức năng nào lỗi, chụp màn hình kết quả gửi lại để sửa.
- Bản build đang ký bằng khóa debug, đủ để cài và dùng. Muốn phát hành rộng thì nên tạo khóa ký riêng
  (Build → Generate Signed Bundle / APK).
