# Quản lý cư trú

Trang **Quản lý cư trú** (`/rental-operations`) hiển thị theo lượt thuê và quyền
tài khoản. Sinh viên gửi yêu cầu; chủ trọ xử lý các yêu cầu thuộc phòng của mình.

## Luồng hiện có

- **Đổi phòng:** sinh viên chọn phòng còn trống cùng chủ trọ. Chủ trọ duyệt hoặc
  từ chối. Khi duyệt, lượt thuê và hợp đồng được chuyển sang phòng mới, tiền thuê
  áp dụng theo giá phòng mới; hệ thống lưu lại phòng và tiền thuê trước/sau.
- **Người ở cùng:** chủ trọ hoặc sinh viên khai báo, xem và gỡ thành viên. Số
  người được kiểm tra theo sức chứa phòng và dùng cho các khoản tính theo đầu
  người.
- **Trả phòng:** sinh viên đăng ký ngày trả; chủ trọ lên lịch, ghi tình trạng
  từng tài sản và hoàn tất kiểm tra. Phí khấu trừ tài sản được đưa vào hóa đơn
  quyết toán hiện có. Không thể lập quyết toán khi yêu cầu trả phòng còn mở.
- **Xe và phí gửi xe:** sinh viên đăng ký xe; chủ trọ duyệt và đặt phí hàng
  tháng. Phí được tính theo số ngày xe được duyệt trong kỳ hóa đơn và kỳ
  quyết toán.
- **Lưu trú tạm thời:** sinh viên đăng ký tên khách, thời gian và mục đích; chủ
  trọ duyệt/từ chối và có thể đánh dấu hoàn tất sau ngày kết thúc.
- **Sự cố:** sinh viên gửi tiêu đề, mô tả và mức độ. Chủ trọ hoặc quản trị viên
  phân công cho chủ trọ phụ trách/quản trị viên; người được phân công hoặc quản
  trị viên cập nhật tiến độ đến khi giải quyết hoặc đóng báo cáo. Cả hai bên xem
  được lịch sử cập nhật.

## API

Các API dùng tiền tố `/api/v1/billing` và xác thực bearer token:

- `GET /tenancies/{id}/room-change-options`,
  `POST /tenancies/{id}/room-changes`, `GET /room-changes/mine`,
  `PATCH /room-changes/{id}`
- `GET/POST /tenancies/{id}/residents`, `DELETE /residents/{id}`
- `GET/POST /tenancies/{id}/move-outs`,
  `PATCH /move-outs/{id}/schedule`,
  `POST /move-outs/{id}/assets`, `PATCH /move-outs/{id}/inspect`,
  `PATCH /move-outs/{id}/cancel`
- `GET/POST /tenancies/{id}/vehicles`,
  `PATCH /vehicles/{id}/decision`, `PATCH /vehicles/{id}/remove`
- `GET/POST /tenancies/{id}/temporary-stays`,
  `PATCH /temporary-stays/{id}/decision`,
  `PATCH /temporary-stays/{id}/complete`
- `GET/POST /tenancies/{id}/incidents`,
  `PATCH /incidents/{id}/assign`, `PATCH /incidents/{id}/progress`

Trạng thái và quyền được kiểm tra tại backend; các thao tác gửi thông báo cho
bên còn lại. Schema được thêm bằng Flyway migration V13.
