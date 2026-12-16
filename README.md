
# HoaKhanh Rental

Website tìm kiếm và quản lý phòng trọ cho sinh viên
khu vực Hòa Khánh, Đà Nẵng.

## Công nghệ

Backend:
- Java 21
- Spring Boot 4.1.2
- Spring Security + JWT
- PostgreSQL
- Flyway

Frontend:
- React
- TypeScript
- Vite
- React Router

## Cấu trúc (MVC + chia theo phân hệ)

- backend/backend: Spring Boot
- frontend: React

Dự án tổ chức theo MVC. Frontend (React) là View, backend (Spring Boot)
là Controller và Model, giao tiếp qua REST API. Trong mỗi tầng, code
được chia tiếp theo phân hệ trong báo cáo (tên thư mục = tên phân hệ).

### Phân hệ

| Thư mục   | Phân hệ báo cáo | Nội dung hiện có |
|-----------|-----------------|------------------|
| `account` | MOD-01 Tài khoản và phân quyền | Đăng ký, đăng nhập, hồ sơ, JWT, bảo vệ route, xác minh hồ sơ chủ trọ (FR-03), quản trị tài khoản (FR-04) |
| `room`    | MOD-02 Khu trọ và phòng | Chủ trọ tạo, sửa, xóa phòng, đổi trạng thái, khu trọ (FR-05), tiện nghi (FR-07), dịch vụ và đơn giá (FR-08) |
| `listing` | MOD-03 Tin đăng và tìm kiếm | Trang chủ, tìm kiếm, chi tiết phòng, ảnh phòng, admin duyệt tin, báo cáo tin (FR-14), thống kê và nhắc việc (FR-38, FR-39) |

Tám module FR-03, FR-04, FR-05, FR-07, FR-08, FR-14, FR-38 và FR-39
đã có code, đặt trong ba phân hệ account, room và listing ở trên,
chi tiết ở mục Module của Lê Minh Toàn ở cuối file này. Các phân hệ
còn lại như hợp đồng và thanh toán chưa có code; khi làm, tạo thư mục
cùng tên phân hệ (ví dụ `contract`, `payment`) trong từng tầng bên dưới.

### Backend: `backend/backend/src/main/java/com/hoakhanh/rental`

    controller/<phân hệ>/        C - nhận request HTTP, gọi service
    service/<phân hệ>/           Xử lý nghiệp vụ
    model/entity/<phân hệ>/      M - entity ánh xạ bảng PostgreSQL
    model/repository/<phân hệ>/  M - truy cập dữ liệu (Spring Data JPA)
    model/dto/<phân hệ>/         M - đối tượng request/response
    config/                      Cấu hình Security, JWT, mật khẩu, lưu ảnh (dùng chung)

### Frontend: `frontend/src`

    models/api/<phân hệ>/        M - gọi REST API
    models/types/<phân hệ>/      M - kiểu dữ liệu
    controllers/<phân hệ>/       C - hook useXxxController (state, validate, điều hướng), AuthContext
    views/pages/<phân hệ>/       V - trang, chỉ chứa JSX
    views/components/<phân hệ>/  V - thành phần giao diện dùng lại
    App.tsx                      Khai báo route
    App.css, index.css           Giao diện Warm Minimalism

Quy ước: View không gọi API trực tiếp, chỉ gọi controller hook.
Controller gọi Model để lấy hoặc gửi dữ liệu. Mỗi người chỉ làm trong
thư mục phân hệ của mình để tránh xung đột khi merge.

## Cách chạy trên máy cá nhân (Windows)

Cần cài sẵn: JDK 21, Node.js bản mới, PostgreSQL.

### Bước 1: Tạo cơ sở dữ liệu

Mở PostgreSQL, tạo một database trống tên `hoakhanh_rental`.
Bảng và dữ liệu mẫu sẽ tự tạo khi backend khởi động lần đầu.

### Bước 2: Chạy backend

Mở PowerShell tại thư mục gốc dự án, chạy:

```powershell
cd backend\backend
$env:DB_PASSWORD = "mật khẩu PostgreSQL của bạn"
$env:JWT_SECRET = "aG9ha2hhbmgtbG9jYWwtc2VjcmV0LWtleS0yMDI2LTMxYnl0ZXMh"
.\mvnw.cmd spring-boot:run
```

- `DB_PASSWORD` là mật khẩu tài khoản `postgres` của PostgreSQL trên máy bạn.
- `JWT_SECRET` phải là chuỗi base64 như ví dụ trên. Đặt chuỗi chữ thường
  backend sẽ không khởi động được.
- Chờ tới khi hiện dòng `Started BackendApplication` là backend đã chạy
  ở cổng 8080. Kiểm tra bằng cách mở http://localhost:8080/api/hello,
  thấy dòng `Hoa Khanh Rental Backend is running!` là đúng.
- Giữ nguyên cửa sổ PowerShell này, tắt cửa sổ là backend dừng.

### Bước 3: Chạy frontend

Mở thêm một cửa sổ PowerShell khác tại thư mục gốc dự án, chạy:

```powershell
cd frontend
npm ci
npm run dev
```

`npm ci` chỉ cần chạy lần đầu hoặc khi thư viện thay đổi.
Sau đó mở http://localhost:5173 để dùng web.

### Thứ tự chạy và lỗi hay gặp

- Luôn chạy backend trước, frontend sau. Nếu trang hiện lỗi
  `Không thể tải phòng trọ (HTTP 502)` nghĩa là frontend đã chạy nhưng
  backend chưa chạy hoặc đã dừng; quay lại Bước 2.
- Backend báo lỗi kết nối cơ sở dữ liệu: kiểm tra PostgreSQL đã chạy chưa,
  database `hoakhanh_rental` đã tạo chưa, `DB_PASSWORD` đã đúng chưa.
- Backend báo `FlywayValidateException: Migration checksum mismatch`:
  database cũ đã ghi nhận một bản file migration khác với file hiện tại.
  Nếu database chỉ chứa dữ liệu mẫu, cách nhanh nhất là xóa database
  `hoakhanh_rental` trong pgAdmin, tạo lại database trống cùng tên,
  rồi chạy backend lại. Dữ liệu mẫu, tài khoản demo và ảnh phòng
  sẽ tự tạo lại.
- Cổng 8080 hoặc 5173 bị chiếm: tắt chương trình đang dùng cổng đó rồi chạy lại.
- Khi đăng ký, người dùng chọn vai trò Sinh viên hoặc Chủ trọ.
  Chủ trọ mới đăng ký phải nộp hồ sơ xác minh (FR-03) và được quản trị viên
  duyệt thì tin đăng mới hiển thị công khai. Không đăng ký được vai trò
  quản trị (ADMIN) trên giao diện.
- Ảnh phòng tải lên được lưu trong thư mục `backend/backend/uploads/rooms`
  (cấu hình `app.upload-dir` trong `application.properties`), với điều kiện
  backend được chạy từ thư mục `backend/backend` như Bước 2.
  Phòng mẫu có sẵn 16 ảnh trong thư mục này; 16 ảnh mẫu được đưa lên Git
  cùng dự án, còn ảnh người dùng tải lên sau này thì không.

### Tài khoản demo có sẵn

Mật khẩu chung: `Demo12345678`

| Vai trò | Email |
|---|---|
| Sinh viên | `sinhvien@demo.local` |
| Chủ trọ | `chutro@demo.local` |
| Quản trị viên | `admin@demo.local` |

Đăng nhập chủ trọ sẽ thấy mục Quản lý phòng, đăng nhập admin sẽ thấy
mục Kiểm duyệt ở đầu trang. Chỉ dùng các tài khoản này khi chạy thử
trên máy cá nhân, không dùng khi triển khai thật.

## Module của Lê Minh Toàn (FR-03, FR-04, FR-05, FR-07, FR-08, FR-14, FR-38, FR-39)

| Module | Chức năng | Vào từ giao diện |
|---|---|---|
| FR-03 | Xác minh hồ sơ chủ trọ trước khi đăng tin | Chủ trọ: mục Xác minh hồ sơ. Admin: mục Duyệt hồ sơ chủ trọ |
| FR-04 | Quản trị tài khoản: tìm, khóa, mở khóa, đặt lại mật khẩu, lịch sử thao tác | Admin: mục Quản trị tài khoản |
| FR-05 | Quản lý khu trọ, nội quy, giờ nhận lịch xem phòng | Chủ trọ: mục Khu trọ và dịch vụ |
| FR-07 | Danh mục tiện nghi và gán tiện nghi cho phòng | Admin: mục Danh mục tiện nghi. Chủ trọ: chi tiết phòng, phần Tiện nghi của phòng |
| FR-08 | Dịch vụ và đơn giá theo khu trọ, giữ lịch sử giá | Chủ trọ: mục Khu trọ và dịch vụ, phần Dịch vụ và đơn giá |
| FR-14 | Báo cáo tin vi phạm, đủ 3 tài khoản báo thì tin tự ẩn chờ xử lý | Người dùng đăng nhập: nút Gửi báo cáo ở chi tiết phòng. Admin: mục Báo cáo tin |
| FR-38 | Thống kê tình trạng phòng, tỉ lệ lấp đầy, khoản thu dự kiến | Chủ trọ và admin: mục Thống kê và nhắc việc |
| FR-39 | Công nợ, quá hạn và danh sách nhắc việc vận hành | Chủ trọ và admin: mục Thống kê và nhắc việc |

Quy tắc đã áp dụng:

- Chủ trọ chưa xác minh hồ sơ chỉ tạo được tin nháp. Khi admin duyệt hồ sơ,
  tin nháp tự chuyển sang chờ duyệt tin. Từ chối hồ sơ phải ghi lý do,
  chủ trọ gửi lại hồ sơ bổ sung được và lịch sử hồ sơ được giữ lại.
- Tài khoản bị khóa không đăng nhập được. Mọi thao tác khóa, mở khóa và
  đặt lại mật khẩu đều ghi vào lịch sử thao tác. Tài khoản không bị xóa.
- Khu trọ đã có phòng chỉ chuyển sang ngừng hoạt động, không xóa được.
- Tiện nghi đã gán cho phòng chỉ ngừng dùng, không xóa được. Sửa tiện nghi
  của tin đang hiển thị khiến tin phải duyệt lại.
- Đổi giá dịch vụ thì dòng giá cũ kết thúc hiệu lực, dòng giá mới được thêm,
  không ghi đè và không chồng khoảng hiệu lực. Nước tính theo người hoặc
  theo khối tùy cách tính đã chọn cho dịch vụ.
- Mỗi tài khoản chỉ báo cáo một lần cho mỗi tin. Đủ 3 tài khoản khác nhau
  báo cáo thì tin tự ẩn chờ admin xử lý và ghi kết quả.

Căn cứ dữ liệu của FR-38 và FR-39: khoản thu dự kiến ở FR-38 tính theo
tiền thuê tháng trong hợp đồng đang hoạt động, nếu chưa có hợp đồng thì
tính theo giá phòng đang có người thuê; đây không phải tiền đã thu thực
tế và không gồm điện nước, tiền cọc hay chi phí khác. Công nợ ở FR-39
tính từ các hóa đơn đã chốt chưa thanh toán đủ trong phạm vi quyền của
tài khoản, hóa đơn nháp và hóa đơn đã hủy không tính. Danh sách nhắc
việc còn tổng hợp hóa đơn chưa thanh toán đủ, tin chờ duyệt, tin nháp,
tin đang ẩn, báo cáo chưa xử lý và hồ sơ chủ trọ chưa xác minh.

Dữ liệu mẫu đi kèm: chủ trọ demo đã xác minh hồ sơ, danh mục 8 tiện nghi
đã gán cho phòng mẫu, một khu trọ demo có dịch vụ điện, nước, wifi, vệ
sinh kèm lịch sử giá điện.

## Chức năng bổ sung: yêu thích phòng, liên hệ chủ trọ, thông báo

Ba chức năng này nằm ngoài 40 module trong báo cáo, làm thêm để khép kín
luồng người thuê. Bảng favorites và contact_requests đã có sẵn từ
migration V1, migration V8 bổ sung cột còn thiếu và thêm bảng
notifications. Không sửa các file migration V1 đến V7.

| Chức năng | Cách dùng | Vào từ giao diện |
|---|---|---|
| Yêu thích và lưu phòng | Bấm biểu tượng trái tim trên thẻ phòng hoặc nút Lưu phòng yêu thích ở chi tiết phòng để lưu, bấm lại để bỏ lưu. Mọi vai trò đăng nhập đều dùng được, không lưu trùng một phòng | Trang chủ, chi tiết phòng, mục Phòng đã lưu trên thanh đầu trang và menu bên trái |
| Liên hệ chủ trọ, hẹn xem phòng | Ở chi tiết phòng, nhập nội dung và thời gian hẹn xem phòng nếu có rồi gửi. Chủ trọ đánh dấu Đã liên hệ hoặc Đã xử lý. Không gửi được cho phòng của chính mình, một phòng chỉ có một yêu cầu đang chờ | Chi tiết phòng, phần Liên hệ chủ trọ. Người gửi: mục Yêu cầu liên hệ đã gửi. Chủ trọ: mục Yêu cầu tới phòng |
| Thông báo trong ứng dụng | Chuông trên thanh đầu trang hiện số thông báo chưa đọc. Vào trang Thông báo để xem, đánh dấu đã đọc từng thông báo hoặc đọc tất cả, bấm Mở mục liên quan để tới đúng trang | Chuông thông báo trên thanh đầu trang, mục Thông báo ở menu bên trái |

Thông báo được sinh khi: tin đăng được duyệt hoặc bị từ chối (báo chủ
trọ), hồ sơ xác minh được duyệt hoặc bị từ chối kèm lý do (báo chủ
trọ), có yêu cầu liên hệ mới (báo chủ trọ), yêu cầu liên hệ được chủ
trọ phản hồi (báo người gửi), có báo cáo tin mới (báo quản trị viên).

Cách chạy giữ nguyên như mục Cách chạy trên máy cá nhân ở trên: tạo
database trống, chạy backend bằng Maven kèm DB_PASSWORD và JWT_SECRET
dạng base64, rồi chạy frontend bằng npm run dev. Backend tự áp dụng
migration V1 đến V9 khi khởi động. Nếu database cũ báo lỗi checksum migration,
xóa database mẫu và tạo lại trống cùng tên rồi chạy lại backend.


## Nhánh toan/8-module: ghép với phần hóa đơn FR-28 đến FR-37

Nhánh này ghép giao diện Warm Minimalism, 8 module FR-03, FR-04, FR-05,
FR-07, FR-08, FR-14, FR-38, FR-39 và ba chức năng bổ sung của Toàn với
code hóa đơn, hợp đồng, thanh toán FR-28 đến FR-37 đã có trên nhánh
chính. Code hóa đơn nằm ở các gói controller/billing, service/billing,
model/entity/billing, model/repository/billing và model/dto/billing;
tài liệu hướng dẫn ở docs/HUONG_DAN_FR28_FR37.md.

Thứ tự migration: V1 đến V3 nền tảng, V4 và V5 hóa đơn, V6 tài khoản
demo và ảnh phòng mẫu, V7 tám module của Toàn, V8 yêu thích phòng, liên
hệ chủ trọ và thông báo, V9 dữ liệu demo cho giao diện hóa đơn. Bảng giá
dịch vụ theo khu trọ của FR-08 tên là area_service_prices để không trùng
bảng service_prices của phần hóa đơn. Chạy trên database trống, backend
tự áp dụng đủ V1 đến V9. Nếu database cũ báo lỗi checksum migration, xóa
database mẫu, tạo lại trống cùng tên rồi chạy lại backend.

## Giao diện hóa đơn FR-28 đến FR-37

Backend hóa đơn của Nguyễn Hữu Trường đã có giao diện Warm Minimalism
tại đường dẫn `/billing`. Chủ trọ và quản trị viên vào mục Hóa đơn và
thanh toán trên menu bên trái; sinh viên vào mục Hóa đơn của tôi.

| Module | Chức năng trên giao diện |
|---|---|
| FR-28 | Chủ trọ hoặc quản trị viên ghi chỉ số điện nước theo kỳ |
| FR-29 | Người thuê xác nhận hoặc phản hồi chỉ số; chủ trọ sửa chỉ số chưa khóa |
| FR-30 | Xem lịch sử chỉ số và trạng thái đã khóa theo hóa đơn |
| FR-33 | Lập hóa đơn tháng dạng nháp, chốt hoặc hủy hóa đơn nháp |
| FR-34 | Ghi nhận thanh toán, dùng số dư nộp thừa, xem công nợ và lịch sử thu |
| FR-35 | Người thuê phản ánh hóa đơn; chủ trọ chấp nhận kèm điều chỉnh hoặc không chấp nhận |
| FR-36 | Xem sổ tiền cọc, thu cọc, đối trừ cọc vào hóa đơn, điều chỉnh tăng cọc |
| FR-37 | Lập quyết toán trả phòng, ghi nhận hoàn cọc và hoàn tất thanh lý |

Dữ liệu demo V9 tạo sẵn một phòng đang thuê của chủ trọ demo, hợp đồng
và lượt thuê cho sinh viên demo, đơn giá điện, nước, phí rác và một lần
thu cọc 3.000.000 đồng. Đăng nhập `chutro@demo.local` để ghi chỉ số kỳ
mới, lập và chốt hóa đơn, ghi nhận thanh toán. Đăng nhập
`sinhvien@demo.local` để xác nhận chỉ số, xem hóa đơn và công nợ, gửi
phản ánh. Mật khẩu chung vẫn là `Demo12345678`. Xóa tài khoản và dữ liệu
demo trước khi triển khai thật hoặc nộp bài.

Giới hạn: hệ thống chưa có giao diện tạo hợp đồng và lượt thuê vì phần
đó thuộc module của thành viên khác, nên giao diện hóa đơn chỉ làm việc
với lượt thuê đã có trong cơ sở dữ liệu. Ảnh đồng hồ và chứng từ hiện
nhận đường dẫn chuỗi ở API, giao diện chưa có nút tải file cho phần này.
API bổ sung duy nhất ngoài backend của Trường là
`GET /api/v1/billing/tenancies` trong `BillingOverviewController.java`,
dùng để liệt kê lượt thuê mà tài khoản được xem; không sửa các file
backend hóa đơn sẵn có của Trường.

# HoaKhanh Rental

Website tìm kiếm và quản lý phòng trọ cho sinh viên
khu vực Hòa Khánh, Đà Nẵng.

## Công nghệ

Backend:
- Java 21
- Spring Boot 4.1.2
- Spring Security + JWT
- PostgreSQL
- Flyway

Frontend:
- React
- TypeScript
- Vite
- React Router

## Cấu trúc (MVC + chia theo phân hệ)

- backend/backend: Spring Boot
- frontend: React

Dự án tổ chức theo MVC. Frontend (React) là View, backend (Spring Boot)
là Controller và Model, giao tiếp qua REST API. Trong mỗi tầng, code
được chia tiếp theo phân hệ trong báo cáo (tên thư mục = tên phân hệ).

### Phân hệ

| Thư mục   | Phân hệ báo cáo | Nội dung hiện có |
|-----------|-----------------|------------------|
| `account` | MOD-01 Tài khoản và phân quyền | Đăng ký, đăng nhập, hồ sơ, JWT, bảo vệ route, xác minh hồ sơ chủ trọ (FR-03), quản trị tài khoản (FR-04) |
| `room`    | MOD-02 Khu trọ và phòng | Chủ trọ tạo, sửa, xóa phòng, đổi trạng thái, khu trọ (FR-05), tiện nghi (FR-07), dịch vụ và đơn giá (FR-08) |
| `listing` | MOD-03 Tin đăng và tìm kiếm | Trang chủ, tìm kiếm, chi tiết phòng, ảnh phòng, admin duyệt tin, báo cáo tin (FR-14), thống kê và nhắc việc (FR-38, FR-39) |

Tám module FR-03, FR-04, FR-05, FR-07, FR-08, FR-14, FR-38 và FR-39
đã có code, đặt trong ba phân hệ account, room và listing ở trên,
chi tiết ở mục Module của Lê Minh Toàn ở cuối file này. Các phân hệ
còn lại như hợp đồng và thanh toán chưa có code; khi làm, tạo thư mục
cùng tên phân hệ (ví dụ `contract`, `payment`) trong từng tầng bên dưới.

### Backend: `backend/backend/src/main/java/com/hoakhanh/rental`

    controller/<phân hệ>/        C - nhận request HTTP, gọi service
    service/<phân hệ>/           Xử lý nghiệp vụ
    model/entity/<phân hệ>/      M - entity ánh xạ bảng PostgreSQL
    model/repository/<phân hệ>/  M - truy cập dữ liệu (Spring Data JPA)
    model/dto/<phân hệ>/         M - đối tượng request/response
    config/                      Cấu hình Security, JWT, mật khẩu, lưu ảnh (dùng chung)

### Frontend: `frontend/src`

    models/api/<phân hệ>/        M - gọi REST API
    models/types/<phân hệ>/      M - kiểu dữ liệu
    controllers/<phân hệ>/       C - hook useXxxController (state, validate, điều hướng), AuthContext
    views/pages/<phân hệ>/       V - trang, chỉ chứa JSX
    views/components/<phân hệ>/  V - thành phần giao diện dùng lại
    App.tsx                      Khai báo route
    App.css, index.css           Giao diện Warm Minimalism

Quy ước: View không gọi API trực tiếp, chỉ gọi controller hook.
Controller gọi Model để lấy hoặc gửi dữ liệu. Mỗi người chỉ làm trong
thư mục phân hệ của mình để tránh xung đột khi merge.

## Cách chạy trên máy cá nhân (Windows)

Cần cài sẵn: JDK 21, Node.js bản mới, PostgreSQL.

### Bước 1: Tạo cơ sở dữ liệu

Mở PostgreSQL, tạo một database trống tên `hoakhanh_rental`.
Bảng và dữ liệu mẫu sẽ tự tạo khi backend khởi động lần đầu.

### Bước 2: Chạy backend

Mở PowerShell tại thư mục gốc dự án, chạy:

```powershell
cd backend\backend
$env:DB_PASSWORD = "mật khẩu PostgreSQL của bạn"
$env:JWT_SECRET = "aG9ha2hhbmgtbG9jYWwtc2VjcmV0LWtleS0yMDI2LTMxYnl0ZXMh"
.\mvnw.cmd spring-boot:run
```

- `DB_PASSWORD` là mật khẩu tài khoản `postgres` của PostgreSQL trên máy bạn.
- `JWT_SECRET` phải là chuỗi base64 như ví dụ trên. Đặt chuỗi chữ thường
  backend sẽ không khởi động được.
- Chờ tới khi hiện dòng `Started BackendApplication` là backend đã chạy
  ở cổng 8080. Kiểm tra bằng cách mở http://localhost:8080/api/hello,
  thấy dòng `Hoa Khanh Rental Backend is running!` là đúng.
- Giữ nguyên cửa sổ PowerShell này, tắt cửa sổ là backend dừng.

### Bước 3: Chạy frontend

Mở thêm một cửa sổ PowerShell khác tại thư mục gốc dự án, chạy:

```powershell
cd frontend
npm ci
npm run dev
```

`npm ci` chỉ cần chạy lần đầu hoặc khi thư viện thay đổi.
Sau đó mở http://localhost:5173 để dùng web.

### Thứ tự chạy và lỗi hay gặp

- Luôn chạy backend trước, frontend sau. Nếu trang hiện lỗi
  `Không thể tải phòng trọ (HTTP 502)` nghĩa là frontend đã chạy nhưng
  backend chưa chạy hoặc đã dừng; quay lại Bước 2.
- Backend báo lỗi kết nối cơ sở dữ liệu: kiểm tra PostgreSQL đã chạy chưa,
  database `hoakhanh_rental` đã tạo chưa, `DB_PASSWORD` đã đúng chưa.
- Backend báo `FlywayValidateException: Migration checksum mismatch`:
  database cũ đã ghi nhận một bản file migration khác với file hiện tại.
  Nếu database chỉ chứa dữ liệu mẫu, cách nhanh nhất là xóa database
  `hoakhanh_rental` trong pgAdmin, tạo lại database trống cùng tên,
  rồi chạy backend lại. Dữ liệu mẫu, tài khoản demo và ảnh phòng
  sẽ tự tạo lại.
- Cổng 8080 hoặc 5173 bị chiếm: tắt chương trình đang dùng cổng đó rồi chạy lại.
- Khi đăng ký, người dùng chọn vai trò Sinh viên hoặc Chủ trọ.
  Chủ trọ mới đăng ký phải nộp hồ sơ xác minh (FR-03) và được quản trị viên
  duyệt thì tin đăng mới hiển thị công khai. Không đăng ký được vai trò
  quản trị (ADMIN) trên giao diện.
- Ảnh phòng tải lên được lưu trong thư mục `backend/backend/uploads/rooms`
  (cấu hình `app.upload-dir` trong `application.properties`), với điều kiện
  backend được chạy từ thư mục `backend/backend` như Bước 2.
  Phòng mẫu có sẵn 16 ảnh trong thư mục này; 16 ảnh mẫu được đưa lên Git
  cùng dự án, còn ảnh người dùng tải lên sau này thì không.

### Tài khoản demo có sẵn

Mật khẩu chung: `Demo12345678`

| Vai trò | Email |
|---|---|
| Sinh viên | `sinhvien@demo.local` |
| Chủ trọ | `chutro@demo.local` |
| Quản trị viên | `admin@demo.local` |

Đăng nhập chủ trọ sẽ thấy mục Quản lý phòng, đăng nhập admin sẽ thấy
mục Kiểm duyệt ở đầu trang. Chỉ dùng các tài khoản này khi chạy thử
trên máy cá nhân, không dùng khi triển khai thật.

## Module của Lê Minh Toàn (FR-03, FR-04, FR-05, FR-07, FR-08, FR-14, FR-38, FR-39)

| Module | Chức năng | Vào từ giao diện |
|---|---|---|
| FR-03 | Xác minh hồ sơ chủ trọ trước khi đăng tin | Chủ trọ: mục Xác minh hồ sơ. Admin: mục Duyệt hồ sơ chủ trọ |
| FR-04 | Quản trị tài khoản: tìm, khóa, mở khóa, đặt lại mật khẩu, lịch sử thao tác | Admin: mục Quản trị tài khoản |
| FR-05 | Quản lý khu trọ, nội quy, giờ nhận lịch xem phòng | Chủ trọ: mục Khu trọ và dịch vụ |
| FR-07 | Danh mục tiện nghi và gán tiện nghi cho phòng | Admin: mục Danh mục tiện nghi. Chủ trọ: chi tiết phòng, phần Tiện nghi của phòng |
| FR-08 | Dịch vụ và đơn giá theo khu trọ, giữ lịch sử giá | Chủ trọ: mục Khu trọ và dịch vụ, phần Dịch vụ và đơn giá |
| FR-14 | Báo cáo tin vi phạm, đủ 3 tài khoản báo thì tin tự ẩn chờ xử lý | Người dùng đăng nhập: nút Gửi báo cáo ở chi tiết phòng. Admin: mục Báo cáo tin |
| FR-38 | Thống kê tình trạng phòng, tỉ lệ lấp đầy, khoản thu dự kiến | Chủ trọ và admin: mục Thống kê và nhắc việc |
| FR-39 | Công nợ, quá hạn và danh sách nhắc việc vận hành | Chủ trọ và admin: mục Thống kê và nhắc việc |

Quy tắc đã áp dụng:

- Chủ trọ chưa xác minh hồ sơ chỉ tạo được tin nháp. Khi admin duyệt hồ sơ,
  tin nháp tự chuyển sang chờ duyệt tin. Từ chối hồ sơ phải ghi lý do,
  chủ trọ gửi lại hồ sơ bổ sung được và lịch sử hồ sơ được giữ lại.
- Tài khoản bị khóa không đăng nhập được. Mọi thao tác khóa, mở khóa và
  đặt lại mật khẩu đều ghi vào lịch sử thao tác. Tài khoản không bị xóa.
- Khu trọ đã có phòng chỉ chuyển sang ngừng hoạt động, không xóa được.
- Tiện nghi đã gán cho phòng chỉ ngừng dùng, không xóa được. Sửa tiện nghi
  của tin đang hiển thị khiến tin phải duyệt lại.
- Đổi giá dịch vụ thì dòng giá cũ kết thúc hiệu lực, dòng giá mới được thêm,
  không ghi đè và không chồng khoảng hiệu lực. Nước tính theo người hoặc
  theo khối tùy cách tính đã chọn cho dịch vụ.
- Mỗi tài khoản chỉ báo cáo một lần cho mỗi tin. Đủ 3 tài khoản khác nhau
  báo cáo thì tin tự ẩn chờ admin xử lý và ghi kết quả.

Căn cứ dữ liệu của FR-38 và FR-39: khoản thu dự kiến ở FR-38 tính theo
tiền thuê tháng trong hợp đồng đang hoạt động, nếu chưa có hợp đồng thì
tính theo giá phòng đang có người thuê; đây không phải tiền đã thu thực
tế và không gồm điện nước, tiền cọc hay chi phí khác. Công nợ ở FR-39
tính từ các hóa đơn đã chốt chưa thanh toán đủ trong phạm vi quyền của
tài khoản, hóa đơn nháp và hóa đơn đã hủy không tính. Danh sách nhắc
việc còn tổng hợp hóa đơn chưa thanh toán đủ, tin chờ duyệt, tin nháp,
tin đang ẩn, báo cáo chưa xử lý và hồ sơ chủ trọ chưa xác minh.

Dữ liệu mẫu đi kèm: chủ trọ demo đã xác minh hồ sơ, danh mục 8 tiện nghi
đã gán cho phòng mẫu, một khu trọ demo có dịch vụ điện, nước, wifi, vệ
sinh kèm lịch sử giá điện.

## Chức năng bổ sung: yêu thích phòng, liên hệ chủ trọ, thông báo

Ba chức năng này nằm ngoài 40 module trong báo cáo, làm thêm để khép kín
luồng người thuê. Bảng favorites và contact_requests đã có sẵn từ
migration V1, migration V8 bổ sung cột còn thiếu và thêm bảng
notifications. Không sửa các file migration V1 đến V7.

| Chức năng | Cách dùng | Vào từ giao diện |
|---|---|---|
| Yêu thích và lưu phòng | Bấm biểu tượng trái tim trên thẻ phòng hoặc nút Lưu phòng yêu thích ở chi tiết phòng để lưu, bấm lại để bỏ lưu. Mọi vai trò đăng nhập đều dùng được, không lưu trùng một phòng | Trang chủ, chi tiết phòng, mục Phòng đã lưu trên thanh đầu trang và menu bên trái |
| Liên hệ chủ trọ, hẹn xem phòng | Ở chi tiết phòng, nhập nội dung và thời gian hẹn xem phòng nếu có rồi gửi. Chủ trọ đánh dấu Đã liên hệ hoặc Đã xử lý. Không gửi được cho phòng của chính mình, một phòng chỉ có một yêu cầu đang chờ | Chi tiết phòng, phần Liên hệ chủ trọ. Người gửi: mục Yêu cầu liên hệ đã gửi. Chủ trọ: mục Yêu cầu tới phòng |
| Thông báo trong ứng dụng | Chuông trên thanh đầu trang hiện số thông báo chưa đọc. Vào trang Thông báo để xem, đánh dấu đã đọc từng thông báo hoặc đọc tất cả, bấm Mở mục liên quan để tới đúng trang | Chuông thông báo trên thanh đầu trang, mục Thông báo ở menu bên trái |

Thông báo được sinh khi: tin đăng được duyệt hoặc bị từ chối (báo chủ
trọ), hồ sơ xác minh được duyệt hoặc bị từ chối kèm lý do (báo chủ
trọ), có yêu cầu liên hệ mới (báo chủ trọ), yêu cầu liên hệ được chủ
trọ phản hồi (báo người gửi), có báo cáo tin mới (báo quản trị viên).

Cách chạy giữ nguyên như mục Cách chạy trên máy cá nhân ở trên: tạo
database trống, chạy backend bằng Maven kèm DB_PASSWORD và JWT_SECRET
dạng base64, rồi chạy frontend bằng npm run dev. Backend tự áp dụng
migration V1 đến V9 khi khởi động. Nếu database cũ báo lỗi checksum migration,
xóa database mẫu và tạo lại trống cùng tên rồi chạy lại backend.


## Nhánh toan/8-module: ghép với phần hóa đơn FR-28 đến FR-37

Nhánh này ghép giao diện Warm Minimalism, 8 module FR-03, FR-04, FR-05,
FR-07, FR-08, FR-14, FR-38, FR-39 và ba chức năng bổ sung của Toàn với
code hóa đơn, hợp đồng, thanh toán FR-28 đến FR-37 đã có trên nhánh
chính. Code hóa đơn nằm ở các gói controller/billing, service/billing,
model/entity/billing, model/repository/billing và model/dto/billing;
tài liệu hướng dẫn ở docs/HUONG_DAN_FR28_FR37.md.

Thứ tự migration: V1 đến V3 nền tảng, V4 và V5 hóa đơn, V6 tài khoản
demo và ảnh phòng mẫu, V7 tám module của Toàn, V8 yêu thích phòng, liên
hệ chủ trọ và thông báo, V9 dữ liệu demo cho giao diện hóa đơn. Bảng giá
dịch vụ theo khu trọ của FR-08 tên là area_service_prices để không trùng
bảng service_prices của phần hóa đơn. Chạy trên database trống, backend
tự áp dụng đủ V1 đến V9. Nếu database cũ báo lỗi checksum migration, xóa
database mẫu, tạo lại trống cùng tên rồi chạy lại backend.

## Giao diện hóa đơn FR-28 đến FR-37

Backend hóa đơn của Nguyễn Hữu Trường đã có giao diện Warm Minimalism
tại đường dẫn `/billing`. Chủ trọ và quản trị viên vào mục Hóa đơn và
thanh toán trên menu bên trái; sinh viên vào mục Hóa đơn của tôi.

| Module | Chức năng trên giao diện |
|---|---|
| FR-28 | Chủ trọ hoặc quản trị viên ghi chỉ số điện nước theo kỳ |
| FR-29 | Người thuê xác nhận hoặc phản hồi chỉ số; chủ trọ sửa chỉ số chưa khóa |
| FR-30 | Xem lịch sử chỉ số và trạng thái đã khóa theo hóa đơn |
| FR-33 | Lập hóa đơn tháng dạng nháp, chốt hoặc hủy hóa đơn nháp |
| FR-34 | Ghi nhận thanh toán, dùng số dư nộp thừa, xem công nợ và lịch sử thu |
| FR-35 | Người thuê phản ánh hóa đơn; chủ trọ chấp nhận kèm điều chỉnh hoặc không chấp nhận |
| FR-36 | Xem sổ tiền cọc, thu cọc, đối trừ cọc vào hóa đơn, điều chỉnh tăng cọc |
| FR-37 | Lập quyết toán trả phòng, ghi nhận hoàn cọc và hoàn tất thanh lý |

Dữ liệu demo V9 tạo sẵn một phòng đang thuê của chủ trọ demo, hợp đồng
và lượt thuê cho sinh viên demo, đơn giá điện, nước, phí rác và một lần
thu cọc 3.000.000 đồng. Đăng nhập `chutro@demo.local` để ghi chỉ số kỳ
mới, lập và chốt hóa đơn, ghi nhận thanh toán. Đăng nhập
`sinhvien@demo.local` để xác nhận chỉ số, xem hóa đơn và công nợ, gửi
phản ánh. Mật khẩu chung vẫn là `Demo12345678`. Xóa tài khoản và dữ liệu
demo trước khi triển khai thật hoặc nộp bài.

Giới hạn: hệ thống chưa có giao diện tạo hợp đồng và lượt thuê vì phần
đó thuộc module của thành viên khác, nên giao diện hóa đơn chỉ làm việc
với lượt thuê đã có trong cơ sở dữ liệu. Ảnh đồng hồ và chứng từ hiện
nhận đường dẫn chuỗi ở API, giao diện chưa có nút tải file cho phần này.
API bổ sung duy nhất ngoài backend của Trường là
`GET /api/v1/billing/tenancies` trong `BillingOverviewController.java`,
dùng để liệt kê lượt thuê mà tài khoản được xem; không sửa các file
backend hóa đơn sẵn có của Trường.
