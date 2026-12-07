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

v1.5 gom nhập tay, giọng nói và VietQR vào **Ghi giao dịch**. Trên Tổng quan, app giải thích khoản để dành và hiển thị **Thiếu** khi số cần giữ lớn hơn số dư. Lịch sử có bộ lọc theo ví, loại giao dịch và khoảng ngày.

v1.6 thêm **Hóa đơn** trên Tổng quan. Có thể đặt hóa đơn một lần, hằng tuần hoặc hằng tháng, bật nhắc đến hạn và ghi khoản chi khi thanh toán. Khi đã đặt ngày nhận lương, thẻ Tổng quan tách số tiền cần giữ cho các kỳ hóa đơn chưa trả đến ngày đó khỏi khoản để dành. Khoản quá hạn vẫn được tính cho tới khi ghi thanh toán hoặc xóa lịch.

## Các cải tiến sau v1.6

- **Cài đặt → Sao lưu và xuất dữ liệu** lưu ví, giao dịch, hóa đơn, kế hoạch và ngân sách vào tệp JSON. Khi khôi phục, app kiểm tra tệp và hỏi trước khi thay thế dữ liệu. Tệp CSV dùng để xem lịch sử giao dịch trong bảng tính.
- **Ví → Chạm vào tên ví** để đổi tên, xem lịch sử hoặc nhập số dư thực tế. App ghi chênh lệch thành một dòng điều chỉnh có lý do trong Lịch sử và giữ riêng các khoản thu chi. Ví có số dư bằng 0 có thể cất và dùng lại. Nếu sửa hoặc xóa giao dịch cũ làm số dư của ví đã cất thay đổi, ví sẽ xuất hiện lại.
- **Tổng quan → Ngân sách tháng** đặt giới hạn lặp lại hằng tháng theo danh mục chi. Chạm vào danh mục để mở danh sách khoản chi được tính vào ngân sách tháng này. **Xem tổng kết tháng** hiển thị các danh mục chi nhiều nhất và so sánh với cùng số ngày đã qua của tháng trước.
- **Lịch sử** tìm theo ghi chú có dấu hoặc không dấu, kết hợp với bộ lọc ví, loại, danh mục và ngày. **Nói hoặc gõ khoản chi** cho chọn ví riêng từng dòng trước khi lưu.
- **Ghi giao dịch → Đọc ảnh hóa đơn hoặc chuyển khoản** dùng ML Kit trên thiết bị để gợi ý số tiền, ngày và ghi chú. Kiểm tra lại các trường và chọn ví trước khi lưu.

Khi thiết kế màn hình tiếp theo, dùng màu, kiểu chữ và bo góc từ `FinanceTheme`. Dùng lớp trong mờ cho điều hướng và nút nổi, dùng thẻ nền rõ cho số liệu. Các biểu mẫu dùng `FinanceField` và `FinanceSheet` để giữ cùng cách nhập và xác nhận, với vùng chạm tối thiểu 48 dp cho thao tác chính.

## Lộ trình đề xuất sau v1.4

Ưu tiên để người dùng ghi đúng giao dịch và hiểu số dư trước khi thêm nghiệp vụ mới.

| Phiên bản | Nội dung | Điều kiện phát hành |
| --- | --- | --- |
| v1.5 | Làm rõ số dư, tiền để dành và tiền có thể chi. Dùng **Ghi giao dịch** làm lối vào chung, mở nhập tay trước, đặt giọng nói và VietQR ngay trên cùng màn hình. Thêm bộ lọc lịch sử theo ví, loại giao dịch và ngày. | Người dùng mới tạo ví, ghi khoản chi và tìm lại giao dịch. Kiểm thử số tiền khi chưa đặt kỳ lương, kỳ lương đã qua và khoản để dành vượt số dư. Cài đè từ v1.4 trên máy thật, kiểm tra ví và giao dịch cũ. |
| v1.6 | Thêm hóa đơn đến hạn, khoản định kỳ và nhắc thanh toán. Tách số cần giữ cho hóa đơn khỏi số tiền để dành. Khi ghi thanh toán, liên kết hóa đơn với giao dịch. | Một lần thanh toán chỉ tạo một khoản chi và giải phóng đúng số tiền đã giữ cho hóa đơn. Kiểm thử quá hạn, đổi ngày và thao tác thanh toán lặp. |
| v1.7 | Đổi tên, cất ví đã về 0 và điều chỉnh chênh lệch số dư có dấu vết. Thêm sao lưu, khôi phục và xuất CSV. | Kiểm thử khôi phục trên một thiết bị khác và đối chiếu số dư, lịch sử, kế hoạch. Thử tệp lỗi và nhập lại cùng một bản sao. |
| v1.8 | Thêm ứng hộ, chia tiền nhóm và theo dõi khoản đã trả hoặc còn chờ hoàn. | Với khoản ứng 900.000 ₫ chia ba, ví giảm 900.000 ₫, chi cá nhân là 300.000 ₫ và còn 600.000 ₫ chờ hoàn. Kiểm thử hoàn tiền từng phần. |

Ở v1.5, dùng **Tổng số dư** khi chưa lập kế hoạch, **Còn sau khi để dành** nếu đã giữ tiền nhưng chưa chọn kỳ lương, và **Có thể chi đến kỳ lương** khi ngày còn hiệu lực. Khi kỳ lương đã qua, giữ khoản tiền để dành và cho người dùng chọn ngày mới. Nếu số cần giữ vượt số dư, hiển thị **Thiếu** cùng số tiền chênh lệch. Giải thích các thành phần ngay trên thẻ Tổng quan.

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
| `v1.5` | `1.5` | 6 | `Quan-Ly-Tai-Chinh-v1.5.apk` |
| `v1.6` | `1.6` | 7 | `Quan-Ly-Tai-Chinh-v1.6.apk` |

Tăng `versionCode` ở mỗi lần phát hành, kể cả bản vá, chẳng hạn `v1.1.1`. Để cài đè giữ dữ liệu, dùng cùng `applicationId` và cùng khóa ký kể từ bản đầu. Lưu khóa ký và mật khẩu bên ngoài Git và sao lưu keystore ở nơi an toàn.

## Build trên Windows

Cài JDK 17 và Android SDK 35, đặt `JAVA_HOME` và `ANDROID_HOME`, rồi chạy:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Khi ký release, cung cấp `APK_KEYSTORE_PATH`, `APK_STORE_PASSWORD`, `APK_KEY_ALIAS` và `APK_KEY_PASSWORD` trong môi trường của lệnh `:app:assembleRelease`. Dùng `apksigner verify` trước khi tải APK lên GitHub.

Từ v1.3, chạy thêm `:app:writeUpdateManifest` và đính kèm `app/build/outputs/updates/update.json` cùng APK vào release chính thức. Tên APK phải khớp tag, chẳng hạn `Quan-Ly-Tai-Chinh-v1.3.apk`. App đọc số phiên bản trong `update.json`, đối chiếu SHA-256 từ GitHub và kiểm tra tên gói cùng chữ ký của APK trước khi mở trình cài đặt.
