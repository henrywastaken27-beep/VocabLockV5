# PinQuiz Lock (Android • Kotlin • Jetpack Compose Material 3)

Ứng dụng màn hình khóa ôn từ vựng Anh ↔ Việt theo cấp độ **CEFR (A1–C2)** hoặc **nhập file Excel (`.xlsx`)**.

## Lưu ý về cơ chế khóa trên Android
Từ Android 8+, hệ điều hành không cho phép ứng dụng bên thứ ba thay thế trực tiếp mã PIN/vân tay bảo mật phần cứng của hệ thống. Thay vào đó, **PinQuiz Lock** chạy một *Foreground Service* lắng nghe sự kiện bật màn hình (`ACTION_SCREEN_ON` / `ACTION_USER_PRESENT`) và mở `LockQuizActivity` phủ lên trên màn hình. Sau khi trả lời đúng câu hỏi, bạn nhấn **Mở khóa điện thoại** để tiếp tục sử dụng máy.

## Tính năng chính
- **Hai chiều dịch**: Anh → Việt, Việt → Anh, hoặc Trộn cả hai.
- **Chọn cấp độ CEFR**: A1, A2, B1, B2, C1, C2.
- **Phiên âm IPA**: Hiển thị ngay bên dưới từ tiếng Anh (cỡ chữ nhỏ hơn, in nghiêng).
- **Lấy dữ liệu Internet + đáp án tương đồng**: Gọi Free Dictionary API (`dictionaryapi.dev`) lấy IPA và Datamuse API (`api.datamuse.com`) tìm từ gần nghĩa gây nhiễu; tự động dùng bộ từ vựng CEFR tích hợp sẵn khi mất mạng.
- **Nhập file Excel (`.xlsx`) thuần Android** (không dùng Apache POI nặng):
  - **Cột A**: Từ/câu hỏi (có thể ghi dạng `adapt /əˈdæpt/` để hiển thị phiên âm).
  - **Cột B, C, D, E**: 4 đáp án (mặc định **Cột B là đáp án đúng**; có thể đặt dấu `*` ở đầu một đáp án khác trong B–E để đổi đáp án đúng). App tự động xáo trộn thứ tự khi hiển thị.
- **UI/UX chuẩn Material 3**:
  - Bảng màu tối giản (trung tính + xanh rêu dịu), không gradient tím/xanh, không shadow dày, không emoji làm icon.
  - Lưới **8dp**, padding ngoài **16dp**, khoảng cách item **12dp**.
  - Tối ưu thao tác **1 tay** (đáp án & nút hành động chính đặt ở nửa dưới), vùng chạm ≥ **48dp**, hiển thị tiếng Việt có dấu thoáng dòng.
  - UI **stateless** (nhận state + callback), đủ trạng thái **Loading / Empty / Error**, và **@Preview** cho cả Light/Dark theme.

## Cách xuất file APK bằng Android Studio
1. Giải nén `PinQuizLock_Android_Project.zip`.
2. Mở **Android Studio** (bản Ladybug 2024.2 trở lên) → chọn **Open** → chọn thư mục `PinQuizLock`.
3. Chờ Android Studio tự động tạo Gradle Wrapper và đồng bộ (**Sync Project with Gradle Files**).
4. Vào menu **Build → Build Bundle(s) / APK(s) → Build APK(s)** để nhận file `app-debug.apk`.
5. Cài đặt lên điện thoại, vào **Cài đặt** trong app → cấp quyền **Hiển thị trên ứng dụng khác** → bật **Lớp khóa ôn từ**.
