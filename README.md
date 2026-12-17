# HoaKhanh Rental

Website tìm kiếm và quản lý phòng trọ cho sinh viên khu vực Hòa Khánh, Đà Nẵng.
Sinh viên tìm phòng theo nhu cầu, liên hệ chủ trọ và theo dõi hóa đơn hằng tháng.
Chủ trọ đăng tin, quản lý phòng, ghi chỉ số điện nước và thu tiền trên cùng một hệ thống.

## Công nghệ

Backend:
- Java 21
- Spring Boot
- Spring Security + JWT
- PostgreSQL
- Flyway

Frontend:
- React
- TypeScript
- Vite
- React Router

## Chức năng chính

Sinh viên:
- Tìm phòng theo từ khóa, khu vực, giá và diện tích, xem chi tiết phòng và ảnh phòng
- Lưu phòng yêu thích, so sánh phòng đã lưu, liên hệ chủ trọ, hẹn lịch xem phòng và nhắn tin với chủ trọ
- Xem khoảng cách tới trường, ước tính chi phí tháng đầu và đánh giá phòng
- Xem hóa đơn, xác nhận chỉ số điện nước, theo dõi công nợ và tiền cọc
- Thanh toán trực tuyến ở mức trình diễn mô phỏng trạng thái giao dịch
- Nhận thông báo trong ứng dụng

Chủ trọ:
- Đăng tin phòng trọ, quản lý phòng, khu trọ, tiện nghi và dịch vụ
- Xác minh hồ sơ trước khi tin hiển thị công khai
- Ghi chỉ số điện nước, lập hóa đơn tháng, ghi nhận thanh toán
- Quản lý tiền cọc, quyết toán khi người thuê trả phòng
- Xem thống kê tình trạng phòng, chi phí vận hành, lợi nhuận ước tính và danh sách nhắc việc
- Giao khu cho quản lý kiêm kế toán, gia hạn tin đăng

Quản lý:
- Làm việc trong khu được chủ trọ giao: ghi chỉ số điện nước, lập hóa đơn, ghi nhận thanh toán
- Theo dõi công nợ, xử lý sự cố, ghi chi phí vận hành và xem thống kê của khu

Quản trị viên:
- Kiểm duyệt tin đăng và hồ sơ chủ trọ
- Quản trị tài khoản người dùng
- Quản lý danh mục tiện nghi, xử lý báo cáo tin vi phạm
- Xem thống kê toàn hệ thống, nhật ký đăng nhập và gỡ tin vi phạm

## Cách chạy trên máy cá nhân (Windows)

Cần cài sẵn: JDK 21, Node.js, PostgreSQL.

Bước 1: Tạo cơ sở dữ liệu

Mở PostgreSQL, tạo một database trống tên `hoakhanh_rental`.
Bảng và dữ liệu mẫu sẽ tự tạo khi backend khởi động lần đầu.

Bước 2: Chạy backend

Mở PowerShell tại thư mục gốc dự án, chạy:

```powershell
cd backend\backend
$env:DB_PASSWORD = "mật khẩu PostgreSQL của bạn"
$env:JWT_SECRET = "aG9ha2hhbmgtbG9jYWwtc2VjcmV0LWtleS0yMDI2LTMxYnl0ZXMh"
.\mvnw.cmd spring-boot:run
```

Chờ tới khi hiện dòng `Started BackendApplication` là backend đã chạy ở cổng 8080.
Kiểm tra bằng cách mở http://localhost:8080/api/hello.
Giữ nguyên cửa sổ PowerShell này, tắt cửa sổ là backend dừng.

Bước 3: Chạy frontend

Mở thêm một cửa sổ PowerShell khác tại thư mục gốc dự án, chạy:

```powershell
cd frontend
npm ci
npm run dev
```

`npm ci` chỉ cần chạy lần đầu hoặc khi thư viện thay đổi.
Sau đó mở http://localhost:5173 để dùng web.

## Lỗi hay gặp

- Trang hiện lỗi HTTP 502: frontend đã chạy nhưng backend chưa chạy, quay lại Bước 2.
- Backend báo lỗi kết nối cơ sở dữ liệu: kiểm tra PostgreSQL đã chạy chưa,
  database `hoakhanh_rental` đã tạo chưa, `DB_PASSWORD` đã đúng chưa.
- Backend báo lỗi checksum migration: database cũ không khớp file hiện tại.
  Nếu database chỉ chứa dữ liệu mẫu, xóa database `hoakhanh_rental` trong pgAdmin,
  tạo lại database trống cùng tên rồi chạy backend lại.
- Cổng 8080 hoặc 5173 bị chiếm: tắt chương trình đang dùng cổng đó rồi chạy lại.
