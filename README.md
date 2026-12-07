# Quản lý tài chính cá nhân

Ứng dụng Android dùng Kotlin, Jetpack Compose và Room. Bản đầu lưu dữ liệu trên thiết bị.

Tải APK từ [GitHub Releases](https://github.com/congdu28/Quan-Ly-Tai-Chinh/releases). Bản v1.0 hỗ trợ Android 8.0 trở lên.

## Phạm vi v1.0

- Tạo ví, ghi và sửa giao dịch thu chi, chuyển tiền giữa các ví.
- Xem lịch sử, số dư và số tiền có thể chi đến kỳ lương dựa trên các khoản đã dành trước.
- Bật khóa ứng dụng bằng phương thức xác thực của Android.

v1.1 thêm **Nói hoặc gõ khoản chi**. Ví dụ, câu “Cơm 55k, gửi xe 10k, đều tiền mặt” tạo hai bản nháp có thể chỉnh trước khi lưu. Phần phân tích nội dung chạy trên máy. Khả năng nhận dạng mic tiếng Việt và nhu cầu kết nối internet phụ thuộc dịch vụ giọng nói của thiết bị.

v1.2 thêm **Quét VietQR từ ảnh** trong Tổng quan và Lịch sử. Chọn ảnh chứa mã chuyển khoản NAPAS để điền khoản chi. App đọc ảnh trên máy, hiển thị người nhận đã che bớt số tài khoản và cho kiểm tra số tiền trước khi lưu. Nếu mã thiếu số tiền, nhập số tiền thực tế đã thanh toán.

Từ v1.3, mở **Cài đặt → Cập nhật ứng dụng** để kiểm tra bản mới hoặc bật thông báo. App kiểm tra GitHub Releases khi mở và định kỳ khoảng bốn giờ khi có mạng. Android có thể dời lần kiểm tra nền. Chạm vào thông báo để mở mục cập nhật, tải APK và xác nhận cài đặt bằng trình cài đặt Android.

v1.4 thiết kế lại giao diện theo phong cách kính mờ, gồm thanh điều hướng nổi, thẻ số dư rõ hơn, phím ghi nhanh và các biểu mẫu mở từ dưới màn hình. Giao diện sáng và tối theo cài đặt điện thoại.

Khi thiết kế màn hình tiếp theo, dùng màu, kiểu chữ và bo góc từ `FinanceTheme`. Dùng lớp trong mờ cho điều hướng và nút nổi, dùng thẻ nền rõ cho số liệu. Các biểu mẫu dùng `FinanceField` và `FinanceSheet` để giữ cùng cách nhập và xác nhận, với vùng chạm tối thiểu 48 dp cho thao tác chính.

## Quy trình phát triển và kiểm thử

1. Làm theo từng tính năng trên nhánh `codex/...` và viết kiểm thử cho nghiệp vụ có thể ảnh hưởng đến số dư.
2. GitHub Actions chạy unit test, Android lint và build khi có pull request hoặc push lên `main`. Bài kiểm thử giao diện trên máy giả lập đi qua luồng tạo ví, ghi chi tiêu, xem số dư và mở lại màn hình lịch sử.
3. Khi các kiểm tra đạt, build và ký APK từ commit phát hành, xác minh chữ ký và đối chiếu phiên bản với tag. Push commit và tag lên GitHub rồi đính kèm APK vào GitHub Releases. Mỗi release có danh sách thay đổi và các bước kiểm thử tương ứng.
4. Cài APK trên máy thật. Khi có bản kế tiếp, cài đè lên bản cũ và kiểm tra dữ liệu trước khi tạo giao dịch mới. Nếu phát hiện lỗi, ghi lại phiên bản, model máy, phiên bản Android, thao tác và kết quả. Phát hành bản sửa với tag và `versionCode` mới.

| Nơi chạy | Các ca ưu tiên |
| --- | --- |
| Unit test | Tính số dư sau thu, chi, sửa và xóa. Chuyển ví chỉ thay đổi số dư từng ví. Số tiền có thể chi phản ánh các khoản đã dành trước. |
| Máy giả lập | Mở app, lưu giao dịch, đóng và mở lại, thử ghi giao dịch khi tắt mạng. Thêm ca nâng cấp cơ sở dữ liệu khi đổi schema. |
| Máy thật | Cài mới, cài đè và giữ dữ liệu. Mở khóa bằng vân tay hoặc khuôn mặt nếu thiết bị hỗ trợ, thử hủy xác thực và dùng phương án dự phòng. Với các bản có mic hoặc QR, thử cấp và từ chối quyền liên quan, đọc tiếng Việt trong môi trường có tiếng ồn và thử mã VietQR có hoặc thiếu số tiền. |

## Phiên bản APK

| Tag Git | `versionName` | `versionCode` | Tệp tải |
| --- | --- | ---: | --- |
| `v1.0` | `1.0` | 1 | `Quan-Ly-Tai-Chinh-v1.0.apk` |
| `v1.1` | `1.1` | 2 | `Quan-Ly-Tai-Chinh-v1.1.apk` |
| `v1.2` | `1.2` | 3 | `Quan-Ly-Tai-Chinh-v1.2.apk` |
| `v1.3` | `1.3` | 4 | `Quan-Ly-Tai-Chinh-v1.3.apk` |
| `v1.4` | `1.4` | 5 | `Quan-Ly-Tai-Chinh-v1.4.apk` |

Tăng `versionCode` ở mỗi lần phát hành, kể cả bản vá, chẳng hạn `v1.1.1`. Để cài đè giữ dữ liệu, dùng cùng `applicationId` và cùng khóa ký kể từ bản đầu. Lưu khóa ký và mật khẩu bên ngoài Git và sao lưu keystore ở nơi an toàn.

## Build trên Windows

Cài JDK 17 và Android SDK 35, đặt `JAVA_HOME` và `ANDROID_HOME`, rồi chạy:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Khi ký release, cung cấp `APK_KEYSTORE_PATH`, `APK_STORE_PASSWORD`, `APK_KEY_ALIAS` và `APK_KEY_PASSWORD` trong môi trường của lệnh `:app:assembleRelease`. Dùng `apksigner verify` trước khi tải APK lên GitHub.

Từ v1.3, chạy thêm `:app:writeUpdateManifest` và đính kèm `app/build/outputs/updates/update.json` cùng APK vào release chính thức. Tên APK phải khớp tag, chẳng hạn `Quan-Ly-Tai-Chinh-v1.3.apk`. App đọc số phiên bản trong `update.json`, đối chiếu SHA-256 từ GitHub và kiểm tra tên gói cùng chữ ký của APK trước khi mở trình cài đặt.
