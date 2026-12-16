# Backend FR-28 đến FR-37 (chỉ số, hóa đơn, thanh toán, cọc, quyết toán)

Code được viết cho repo `truqhvyuh/HoaKhanhRental`, **chưa sửa file nào có sẵn**.
Toàn bộ là file mới. Chép thư mục `backend/` trong gói này đè lên `backend/` của repo.

## Bảng vị trí

Đường dẫn gốc: `backend/backend/src/main/java/com/hoakhanh/rental/`

| FR | Chức năng | Controller | Service | Endpoint chính |
|----|-----------|-----------|---------|----------------|
| FR-28 | Ghi chỉ số điện nước | `controller/MeterReadingController` | `service/MeterReadingService` (create, saveReading) | `POST /api/v1/billing/tenancies/{id}/meter-readings` |
| FR-29 | Người thuê xác nhận / phản hồi, quản lý sửa | `controller/MeterReadingController` | `service/MeterReadingService` (update, confirm, dispute) | `PUT /meter-readings/{id}`, `POST /meter-readings/{id}/confirm`, `POST /meter-readings/{id}/dispute` |
| FR-30 | Khóa chỉ số, tra cứu lịch sử | `controller/MeterReadingController` | `service/MeterReadingService` (lock, history) | `GET /tenancies/{id}/meter-readings` |
| FR-33 | Lập hóa đơn tháng | `controller/InvoiceController` | `service/InvoiceService`, `service/InvoiceCalculator` | `POST /tenancies/{id}/invoices/monthly`, `POST /invoices/{id}/issue` |
| FR-34 | Thanh toán và công nợ | `controller/PaymentController` | `service/PaymentService` | `POST /invoices/{id}/payments`, `GET /tenancies/{id}/debt` |
| FR-35 | Phản ánh và hóa đơn điều chỉnh | `controller/InvoiceDisputeController` | `service/InvoiceDisputeService` | `POST /invoices/{id}/disputes`, `POST /disputes/{id}/resolve` |
| FR-36 | Tiền cọc và đối trừ | `controller/DepositController` | `service/DepositService` | `GET/POST /contracts/{id}/deposit` |
| FR-37 | Quyết toán trả phòng, hoàn cọc | `controller/SettlementController` | `service/SettlementService` | `POST /tenancies/{id}/settlement` (+ `/refund`, `/complete`) |

(Mọi endpoint nằm dưới tiền tố `/api/v1/billing`.)

Các file dùng chung:
- `entity/`: Contract, Tenancy, ServicePrice, AuditLog, MeterReading, Invoice, InvoiceItem, Payment, InvoiceDispute, DepositTransaction, Settlement, BaseEntity và các enum.
- `repository/`: 10 repository tương ứng.
- `dto/BillingDtos.java`: toàn bộ request/response.
- `service/BillingAccess` (phân quyền), `AuditService` (ENT-22), `BillingTime` (giờ Việt Nam).
- `resources/db/migration/V4__billing_prerequisites.sql`, `V5__create_billing_tables.sql`.
- `docs/billing-test-data.sql`: dữ liệu thử thủ công (không phải migration).

## Cần biết trước khi merge

1. **Bảng nền (V4).** Repo hiện chưa có hợp đồng, lượt thuê, đơn giá dịch vụ, nhật ký thao tác.
   Tôi tạo bản tối thiểu trong `V4__billing_prerequisites.sql` để FR-28..37 chạy được.
   Nếu bạn cùng nhóm đã làm FR-08, FR-21..23, ENT-22 thì đối chiếu rồi sửa/bỏ bảng tương ứng.
2. **Số phiên bản Flyway.** Nếu nhánh khác đã dùng V4/V5 thì đổi số cho khớp.
   Không sửa migration đã chạy (đúng quy định trong README).
3. **Phân quyền.** "Quản lý" = tài khoản ADMIN hoặc LANDLORD là chủ phòng. "Người thuê" = tài khoản là người thuê của lượt thuê.
   Chưa sửa `SecurityConfig` vì `anyRequest().authenticated()` đã bao phủ; quyền kiểm tra trong service.
4. **Ảnh đồng hồ / chứng từ** nhận dưới dạng đường dẫn (URL) chuỗi, chưa có upload file riêng.
5. **Hạn thanh toán** mặc định 7 ngày, đổi bằng `app.billing.due-days` trong `application.properties` (không bắt buộc).
6. **Chưa làm frontend.** Chỉ backend.
7. **Chưa biên dịch bằng Maven** (môi trường của tôi không tải được thư viện). Đã chạy thử V1..V5 trên PostgreSQL 16 thành công.
   Bạn chạy `mvnw.cmd spring-boot:run` để kiểm tra lần đầu và báo lỗi nếu có.

## Quy tắc nghiệp vụ đã cài

- Chỉ số đầu lấy từ kỳ trước; số cuối >= số đầu; nước khoán theo người thì không nhập chỉ số nước; mỗi lượt thuê một bản ghi mỗi kỳ.
- Chỉ số bị người thuê phản hồi thì không lập hóa đơn cho đến khi quản lý sửa. Chốt hóa đơn mới khóa chỉ số; chỉ số đã khóa không sửa.
- Hóa đơn: tiền phòng, điện, nước, phí bắt buộc theo đơn giá hiệu lực cuối kỳ; kỳ đầu/cuối tính theo số ngày ở; thiếu chỉ số / thiếu giá / trùng kỳ thì không chốt.
- Thanh toán: số tiền > 0; phần vượt thành số dư nộp thừa; dùng số dư để trả hóa đơn không vượt số dư; bản ghi đã xác nhận không có API sửa/xóa.
- Điều chỉnh: không ghi đè hóa đơn đã chốt; tạo hóa đơn điều chỉnh (tăng hoặc giảm) liên kết hóa đơn gốc; mỗi hóa đơn chỉ một phản ánh đang xử lý.
- Cọc: sổ riêng; đối trừ phải gắn hóa đơn, không vượt cọc còn lại và không vượt nợ; thu cọc không vượt mức thỏa thuận trong hợp đồng.
- Quyết toán: tính kỳ cuối theo ngày, cộng khấu trừ, dùng số dư rồi đối trừ cọc; kết quả HOÀN CỌC / THU THÊM / VỪA ĐỦ. Chỉ thanh lý khi hết nợ và cọc về 0; hoàn cọc chỉ một lần.

## Quy trình thử nhanh

1. Chạy `docs/billing-test-data.sql` (xem hướng dẫn đầu file).
2. Chủ trọ: ghi chỉ số kỳ → tạo hóa đơn nháp → chốt.
3. Người thuê: xác nhận chỉ số, xem hóa đơn, phản ánh.
4. Chủ trọ: thu tiền, thu cọc, đối trừ, quyết toán, hoàn cọc, thanh lý.

## Đẩy lên GitHub

```
git checkout -b feature/fr-28-37-billing
# chép thư mục backend/ và docs/ của gói này vào gốc repo
git add backend docs
git commit -m "Add billing module FR-28..FR-37"
git push -u origin feature/fr-28-37-billing
```
Sau đó tạo Pull Request như quy trình nhóm.
