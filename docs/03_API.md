# 03 – Hợp đồng API (frontend ↔ backend)

- Dữ liệu trao đổi dạng JSON, UTF-8. Tiền tệ là số nguyên VNĐ.
- **CSRF đang bật**: mọi request `POST/PATCH` phải gửi header `X-XSRF-TOKEN` (lấy từ cookie `XSRF-TOKEN`). File `static/js/common.js` (`App.api`) đã tự làm việc này.
- Lỗi luôn trả theo mẫu `ApiError`:

```json
{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Số lượng phải lớn hơn 0.",
  "path": "/api/orders", "errors": { "items[0].quantity": "Số lượng phải lớn hơn 0." } }
```

`errors` là danh sách lỗi theo từng trường (có thể rỗng), frontend dùng để tô đỏ ô nhập.

| Mã | Khi nào |
|---|---|
| 400 | Dữ liệu không hợp lệ (validation, món ngừng bán, quá 3 topping, thiếu địa chỉ...) |
| 401 | Gọi API nhân viên khi chưa đăng nhập |
| 403 | Đăng nhập nhưng không đủ quyền, hoặc thiếu/sai CSRF token |
| 404 | Không tìm thấy món/đơn (kể cả tra cứu đơn sai SĐT) |
| 409 | Chuyển trạng thái sai quy trình hoặc bấm 2 lần cùng trạng thái |

## 1. API công khai (khách, không cần đăng nhập)

| Phương thức | Đường dẫn | Mô tả |
|---|---|---|
| GET | `/api/categories` | Danh mục đang hiển thị |
| GET | `/api/products?categoryId=&keyword=` | Món đang bán (không trả món ẩn hoặc thuộc danh mục ẩn) |
| GET | `/api/products/{id}` | Chi tiết 1 món |
| GET | `/api/options` | Size, topping đang bán, mức đá, mức đường, giá trị mặc định, giới hạn topping và số lượng |
| POST | `/api/orders/preview` | Tính thử giá giỏ hàng (không lưu) – body giống tạo đơn |
| POST | `/api/orders` | Tạo đơn → **201 Created** + header `Location` |
| GET | `/api/orders/{id}?phone=` | Tra cứu đơn bằng mã đơn + SĐT |
| POST | `/api/orders/{id}/cancel` | Khách tự hủy (chỉ khi đơn đang "Chờ xác nhận") |

### Tạo đơn – `POST /api/orders`

```json
{
  "customerName": "Nguyễn Văn A",
  "phone": "0901234567",
  "deliveryMethod": "DELIVERY",
  "deliveryAddress": "12 Lê Lợi, Quận 1",
  "note": "Giao giờ hành chính",
  "items": [
    { "productId": 1, "quantity": 2, "sizeId": 2, "iceLevel": "LESS", "sugarLevel": 50, "toppingIds": [1, 2] },
    { "productId": 5, "quantity": 1 }
  ]
}
```

- `deliveryMethod`: `DELIVERY` (mặc định, bắt buộc có địa chỉ) hoặc `PICKUP`.
- `sizeId` bỏ trống = size mặc định; `iceLevel`: `NONE/LESS/NORMAL/MORE` (mặc định `NORMAL`); `sugarLevel`: `0/30/50/70/100` (mặc định `70`).
- Không có trường giá: nếu gửi `unitPrice`, `totalAmount`... sẽ bị bỏ qua, backend tự tính từ CSDL.
- Phản hồi là `OrderResponse`: mã đơn, trạng thái, danh sách món kèm đơn giá/thành tiền do backend tính, `totalAmount`, lịch sử trạng thái.

### Khách hủy đơn – `POST /api/orders/{id}/cancel`

```json
{ "phone": "0901234567", "reason": "Đặt nhầm món" }
```

## 2. API tài khoản khách (đã đăng nhập)

| Phương thức | Đường dẫn | Mô tả |
|---|---|---|
| GET | `/api/me` | Thông tin người đang đăng nhập (dùng điền sẵn form đặt hàng) |
| GET | `/api/me/orders` | Đơn của tôi |

## 3. API nhân viên (`STAFF` hoặc `MANAGER`)

| Phương thức | Đường dẫn | Mô tả |
|---|---|---|
| GET | `/api/staff/orders?status=&date=yyyy-MM-dd&keyword=` | Danh sách đơn, lọc theo trạng thái/ngày/mã đơn, tên, SĐT |
| GET | `/api/staff/orders/stats` | Số liệu dashboard |
| GET | `/api/staff/orders/kitchen` | Đơn cho màn hình pha chế |
| GET | `/api/staff/orders/{id}` | Chi tiết đơn + các trạng thái được phép chuyển tiếp (`nextStatuses`) |
| PATCH | `/api/staff/orders/{id}/status` | Chuyển trạng thái |
| GET | `/api/staff/delivery-partners` | Đối tác giao hàng đang hoạt động |

### Chuyển trạng thái – `PATCH /api/staff/orders/{id}/status`

```json
{ "status": "DELIVERING", "partnerId": 1, "trackingCode": "GRB123", "shippingFee": 15000, "note": "" }
```

- `CANCELLED` bắt buộc `cancelReason`; `DELIVERING` bắt buộc `partnerId`.
- Quy trình hợp lệ:

| Từ | Được chuyển sang |
|---|---|
| PENDING | CONFIRMED, CANCELLED |
| CONFIRMED | PREPARING, CANCELLED |
| PREPARING | READY |
| READY | DELIVERING (giao tận nơi) hoặc COMPLETED (nhận tại quầy) |
| DELIVERING | COMPLETED, CANCELLED |
| COMPLETED, CANCELLED | (kết thúc, không chuyển được nữa) |

Chuyển sai quy trình → **409**. Đơn được khóa dòng khi cập nhật nên 2 người bấm cùng lúc thì chỉ 1 lần thành công.

## 4. API báo cáo (chỉ `MANAGER`)

| Phương thức | Đường dẫn | Mô tả |
|---|---|---|
| GET | `/api/staff/reports/daily?date=yyyy-MM-dd` | Báo cáo 1 ngày (bỏ trống = hôm nay): tổng đơn, đơn hoàn tất/hủy/đang xử lý, doanh thu, giá trị đơn trung bình, món bán chạy |
| GET | `/api/staff/reports/range?from=&to=` | Doanh thu theo từng ngày (bỏ trống = 7 ngày gần nhất) |

Doanh thu chỉ tính đơn `COMPLETED`, theo múi giờ `Asia/Ho_Chi_Minh`.

## 5. Thay đổi liên quan kho nguyên liệu (bản cập nhật)

- `POST /api/orders`: nếu tồn kho hiện tại không đủ cho đơn → **400**, `message` dạng "Rất tiếc, cửa hàng tạm hết nguyên liệu cho: Trà sữa matcha...".
- `PATCH /api/staff/orders/{id}/status` với `status = PREPARING`: kho bị trừ theo công thức trong cùng transaction. Thiếu nguyên liệu → **400**, `message` liệt kê nguyên liệu thiếu (ví dụ "Bột matcha cần 15 g, còn 0 g"), đơn giữ nguyên trạng thái.
- `GET /api/staff/orders/kitchen`: mỗi `items[]` có thêm `recipe[]` (`ingredientName`, `unit`, `perUnit`, `total`, `source` = RECIPE/TOPPING); mỗi đơn có thêm `stockWarnings[]` (chỉ tính cho đơn "Đã xác nhận"). Ở các API khác hai trường này là mảng rỗng.

Trang kho (form HTML, có CSRF):

| Phương thức | Đường dẫn | Quyền | Mô tả |
|---|---|---|---|
| GET | `/staff/inventory?filter=low` | STAFF, MANAGER | Tồn kho, cảnh báo, form nhập kho (quản lý có thêm form kiểm kê) |
| POST | `/staff/inventory/import` | STAFF, MANAGER | Phiếu nhập: `ingredientId`, `quantity` (> 0), `unitCost`, `supplierId`, `note` |
| GET | `/staff/inventory/history?ingredientId=&type=&from=&to=` | STAFF, MANAGER | Lịch sử phiếu kho (tối đa 300 dòng) |
| POST | `/admin/inventory/adjust` | MANAGER | Kiểm kê: `ingredientId`, `actualQuantity` (số đếm thực tế), `reason` (bắt buộc) |
| GET/POST | `/admin/ingredients`, `/admin/ingredients/save`, `/admin/ingredients/{id}/toggle` | MANAGER | Danh mục nguyên liệu |
| POST | `/admin/suppliers/save`, `/admin/suppliers/{id}/toggle` | MANAGER | Nhà cung cấp |
| GET/POST | `/admin/products/{id}/recipe` | MANAGER | Công thức: `rows[i].ingredientId`, `rows[i].quantities[sizeId]` |

## 6. Trang quản trị (form HTML, chỉ `MANAGER`)

Các trang `/admin/products`, `/admin/categories`, `/admin/options`, `/admin/users` dùng form Thymeleaf (POST có CSRF), không phải JSON API. Thao tác "xóa" là **ẩn/khóa** (`/{id}/toggle`) để không làm mất lịch sử đơn cũ.
