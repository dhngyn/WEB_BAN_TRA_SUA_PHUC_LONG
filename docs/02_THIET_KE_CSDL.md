# BƯỚC 2 – THIẾT KẾ CƠ SỞ DỮ LIỆU (SQL Server – database `PHUCLONG`)

Script: `Database/00_create_database.sql` → `01_create_schema.sql` → `02_seed_data.sql` (kiểm tra: `03_check_queries.sql`).

## 1. Sơ đồ quan hệ (ERD)

```
Users 1───N Orders                     (UserId, NULL nếu khách vãng lai)
Categories 1───N Products
Orders 1───N OrderDetails N───1 Products
OrderDetails 1───N OrderDetailToppings N───1 Toppings
Orders 1───N OrderStatusHistory
Orders 1───0..1 Deliveries N───1 DeliveryPartners
Sizes (tra cứu: tên size + phụ thu, lưu bản sao SizeName/SizeExtraPrice vào OrderDetails)
--- Kho & công thức (mục 10.1) ---
Suppliers 1───N Ingredients
Products 1───N ProductRecipes N───1 Ingredients ; ProductRecipes N───1 Sizes
Toppings N───0..1 Ingredients          (nguyên liệu trừ cho 1 phần topping)
Ingredients 1───N InventoryTransactions N───0..1 Orders / Suppliers
```

```mermaid
erDiagram
    Users ||--o{ Orders : "đặt"
    Categories ||--o{ Products : "gồm"
    Orders ||--|{ OrderDetails : "có"
    Products ||--o{ OrderDetails : "được đặt"
    OrderDetails ||--o{ OrderDetailToppings : "thêm"
    Toppings ||--o{ OrderDetailToppings : "được chọn"
    Orders ||--o{ OrderStatusHistory : "ghi log"
    Orders ||--o| Deliveries : "giao bởi"
    DeliveryPartners ||--o{ Deliveries : "nhận giao"
    Suppliers ||--o{ Ingredients : "cung cấp"
    Products ||--o{ ProductRecipes : "công thức"
    Sizes ||--o{ ProductRecipes : "theo size"
    Ingredients ||--o{ ProductRecipes : "dùng trong"
    Ingredients |o--o{ Toppings : "trừ cho topping"
    Ingredients ||--o{ InventoryTransactions : "phiếu kho"
    Orders |o--o{ InventoryTransactions : "xuất pha chế"
    Suppliers |o--o{ InventoryTransactions : "nhập từ"
```

## 2. Bốn bảng bắt buộc (giữ nguyên tên bảng/cột của tài liệu, chỉ bổ sung cột)

### Categories
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| CategoryId | INT IDENTITY | PK |
| CategoryName | NVARCHAR(100) | NOT NULL |
| Description | NVARCHAR(500) | NULL |
| IsActive | BIT | NOT NULL, DEFAULT 1 |

### Products
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| ProductId | INT IDENTITY | PK |
| CategoryId | INT | FK → Categories |
| ProductName | NVARCHAR(150) | NOT NULL |
| Description | NVARCHAR(1000) | NULL |
| Price | DECIMAL(12,2) | NOT NULL, CHECK ≥ 0 |
| ImageUrl | NVARCHAR(500) | NULL (rỗng → ảnh mặc định) |
| IsAvailable | BIT | NOT NULL, DEFAULT 1 |

### Orders
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| OrderId | BIGINT IDENTITY | PK |
| UserId *(bổ sung)* | INT | FK → Users, NULL |
| CustomerName | NVARCHAR(120) | NOT NULL |
| Phone | VARCHAR(20) | NOT NULL |
| DeliveryAddress | NVARCHAR(500) | NOT NULL ("Nhận tại cửa hàng" nếu PICKUP) |
| DeliveryMethod *(bổ sung)* | VARCHAR(20) | DELIVERY / PICKUP |
| OrderDate | DATETIME2 | DEFAULT SYSDATETIME() |
| Status | VARCHAR(30) | CHECK 7 trạng thái, DEFAULT 'PENDING' |
| TotalAmount | DECIMAL(12,2) | CHECK ≥ 0 |
| Note | NVARCHAR(500) | NULL |
| CancelReason *(bổ sung)* | NVARCHAR(500) | NULL |
| UpdatedAt *(bổ sung)* | DATETIME2 | NULL |

### OrderDetails
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| OrderDetailId | BIGINT IDENTITY | PK |
| OrderId | BIGINT | FK → Orders |
| ProductId | INT | FK → Products |
| Quantity | INT | CHECK > 0 |
| BasePrice *(bổ sung)* | DECIMAL(12,2) | giá món lúc đặt |
| SizeName *(bổ sung)* | NVARCHAR(20) | NULL |
| SizeExtraPrice *(bổ sung)* | DECIMAL(12,2) | DEFAULT 0 |
| IceLevel *(bổ sung)* | VARCHAR(20) | NONE/LESS/NORMAL/MORE |
| SugarLevel *(bổ sung)* | INT | 0/30/50/70/100 |
| ToppingPrice *(bổ sung)* | DECIMAL(12,2) | tổng giá topping / 1 ly |
| UnitPrice | DECIMAL(12,2) | = BasePrice + SizeExtraPrice + ToppingPrice |
| LineTotal | computed | `AS (Quantity * UnitPrice) PERSISTED` |

## 3. Bảy bảng mở rộng

| Bảng | Mục đích | Cột chính |
|---|---|---|
| Users | Tài khoản & phân quyền | UserId PK, Username UNIQUE, PasswordHash (BCrypt), FullName, Phone, Email, Address, Role (CUSTOMER/STAFF/MANAGER), IsActive, CreatedAt |
| Sizes | Size ly & phụ thu | SizeId PK, SizeName UNIQUE, ExtraPrice, SortOrder, IsActive |
| Toppings | Topping | ToppingId PK, ToppingName, Price, IsAvailable |
| OrderDetailToppings | Topping của từng dòng đơn (lưu tên + giá lúc đặt) | Id PK, OrderDetailId FK, ToppingId FK, ToppingName, Price |
| OrderStatusHistory | Nhật ký đổi trạng thái (mục 10.4) | HistoryId PK, OrderId FK, FromStatus, ToStatus, ChangedBy, ChangedAt, Note |
| DeliveryPartners | Đơn vị giao (mục 10.2, cập nhật thủ công) | PartnerId PK, PartnerName, PartnerType (INTERNAL/THIRD_PARTY), ContactPhone, IsActive |
| Deliveries | Thông tin giao của 1 đơn | DeliveryId PK, OrderId FK UNIQUE, PartnerId FK, TrackingCode, ShippingFee, Status (DELIVERING/DELIVERED/FAILED), HandedOverAt, CompletedAt, Note |

## 3b. Bốn bảng kho & công thức pha chế (mục 10.1 kế hoạch – bản cập nhật)

| Bảng | Mục đích | Cột chính / ràng buộc |
|---|---|---|
| Suppliers | Nhà cung cấp nguyên liệu | SupplierId PK, SupplierName, Phone, Address, IsActive |
| Ingredients | Nguyên liệu, đơn vị tính, mức tồn tối thiểu, trạng thái | IngredientId PK, IngredientName UNIQUE, Unit, StockQuantity `CHECK >= 0` (không cho tồn âm), MinStock `CHECK >= 0`, SupplierId FK (nhà cung cấp mặc định), IsActive, UpdatedAt |
| ProductRecipes | Định lượng từng nguyên liệu cho 1 ly của 1 sản phẩm theo size | RecipeId PK, ProductId FK, SizeId FK, IngredientId FK, Quantity `CHECK > 0`, UNIQUE (ProductId, SizeId, IngredientId) |
| InventoryTransactions | Phiếu nhập / xuất / điều chỉnh: số lượng, thời điểm, lý do, người thao tác | TransactionId PK, IngredientId FK, TransactionType (IMPORT/EXPORT/ADJUST), Quantity (có dấu: + nhập, − xuất), StockAfter, UnitCost, SupplierId FK, OrderId FK, Reason, CreatedBy, CreatedAt. CHECK: IMPORT > 0, EXPORT < 0, ADJUST ≠ 0. **Index UNIQUE có lọc** `(OrderId, IngredientId) WHERE TransactionType = 'EXPORT'` để chống trừ kho 2 lần |

Cột bổ sung vào bảng cũ:

- `Toppings.IngredientId` (FK, NULL được) + `IngredientQuantity`: nguyên liệu bị trừ cho 1 phần topping (ví dụ Trân châu đen 50 g).
- `OrderDetails.SizeId` (FK, NULL được): để tra đúng công thức theo size khi trừ kho (vẫn giữ `SizeName` lưu lịch sử như cũ).

Quy tắc kho (cài đặt trong `InventoryService`):

1. Thời điểm xuất kho đã chốt: khi đơn chuyển sang `PREPARING`. Định lượng = (công thức món theo size + nguyên liệu topping) × số ly.
2. Trừ kho và đổi trạng thái trong cùng transaction; thiếu nguyên liệu → báo lỗi, đơn giữ `CONFIRMED`, không trừ gì.
3. Chống trừ 2 lần: khóa dòng đơn + kiểm tra đã có phiếu EXPORT + index UNIQUE có lọc. Dòng nguyên liệu được khóa (`PESSIMISTIC_WRITE`, theo thứ tự mã để tránh deadlock) trước khi trừ.
4. Hủy đơn: chỉ hủy được khi chưa pha (chưa trừ kho → không cần hoàn) hoặc đang giao (đã pha xong → nguyên liệu đã dùng, không hoàn).
5. Tồn kho chỉ thay đổi qua phiếu; luôn đối chiếu được `StockQuantity = Σ Quantity` của các phiếu.

## 4. Dữ liệu mẫu (02_seed_data.sql)

- 3 tài khoản: `admin/Admin@123` (MANAGER), `staff/Staff@123` (STAFF), `user/User@123` (CUSTOMER).
- 5 danh mục, 18 sản phẩm (1 món `IsAvailable = 0`, 1 món không có ảnh để thử ảnh mặc định).
- 2 size (M +0đ, L +10.000đ), 7 topping (1 topping tạm hết), 3 đối tác giao.
- Kho: 3 nhà cung cấp (demo), 28 nguyên liệu (trà, sữa, đường, đá, topping, ly, nắp...), công thức cho cả 18 món × 2 size (size L = size M × 1,3, làm tròn), phiếu nhập đầu kỳ và 2 phiếu kiểm kê. Có sẵn 1 nguyên liệu **sắp hết** (Bột matcha 150 g / tối thiểu 200 g) và 1 nguyên liệu **hết hàng** (Thạch lô hội) để demo cảnh báo.
- Đơn mẫu được coi là tạo trước khi áp dụng trừ kho tự động nên không có phiếu xuất; đơn mới chuyển sang "Đang pha chế" mới trừ kho.
- 9 đơn hàng trải 7 ngày gần nhất (đủ trạng thái COMPLETED/CANCELLED/CONFIRMED/PENDING) để dashboard và báo cáo có số liệu ngay.

> Tên món và giá là dữ liệu demo cho đồ án, không phải menu/giá chính thức của thương hiệu.
