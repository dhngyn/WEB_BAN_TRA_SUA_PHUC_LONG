/* =====================================================================
   02_seed_data.sql  (Người 2 - Database)
   Mục đích : Dữ liệu mẫu để chạy thử ngay sau khi cài đặt.
   Chạy SAU 01_create_schema.sql (trên database vừa tạo bảng).

   Ghi chú : Tên món và giá là DỮ LIỆU DEMO cho đồ án, không phải
             menu/giá chính thức của thương hiệu nào.

   Tài khoản mẫu (mật khẩu đã mã hóa BCrypt):
     admin / Admin@123  -> MANAGER (quản lý: menu, báo cáo, tài khoản)
     staff / Staff@123  -> STAFF   (nhân viên: xử lý đơn)
     user  / User@123   -> CUSTOMER (khách hàng có tài khoản)
   ===================================================================== */
USE PHUCLONG;
GO

-- Bắt buộc khi bảng có cột tính toán (LineTotal) và index (SSMS mặc định đã ON)
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

SET NOCOUNT ON;
GO

/* ---------------------------------------------------------------------
   1. Users
   --------------------------------------------------------------------- */
INSERT INTO Users (Username, PasswordHash, FullName, Phone, Email, Address, Role, IsActive)
VALUES
 ('admin', '$2a$10$6NtTIDgP3ZjtmOitJGSNn.RqL7ZiJRfETPyXdxrbDv2vkJW3kwG4a',
  N'Quản lý cửa hàng', '0901000001', 'admin@demo.local', NULL, 'MANAGER', 1),
 ('staff', '$2a$10$gTTS7sevstd8BV4pwbs31.JeDFJElgXoBDMm8jTzEZ8URhwvdihGG',
  N'Nhân viên ca sáng', '0901000002', 'staff@demo.local', NULL, 'STAFF', 1),
 ('user',  '$2a$10$A02j4tffQkfNZEta6KjrnuME.t/ZbiHcdmmcjJZlAadgOZzO71e02',
  N'Nguyễn Văn A', '0900000000', 'user@demo.local',
  N'475A Điện Biên Phủ, Bình Thạnh, TP. Hồ Chí Minh', 'CUSTOMER', 1);
GO

/* ---------------------------------------------------------------------
   2. Categories
   --------------------------------------------------------------------- */
INSERT INTO Categories (CategoryName, Description, IsActive)
VALUES
 (N'Trà sữa',          N'Các loại trà sữa',                     1),  -- 1
 (N'Trà trái cây',     N'Trà kết hợp trái cây tươi mát',        1),  -- 2
 (N'Cà phê',           N'Các món cà phê',                       1),  -- 3
 (N'Trà nguyên chất',  N'Trà pha từ lá trà, không sữa',         1),  -- 4
 (N'Đá xay',           N'Thức uống xay cùng đá',                1);  -- 5
GO

/* ---------------------------------------------------------------------
   3. Products  (ProductId 1..18)
   --------------------------------------------------------------------- */
INSERT INTO Products (CategoryId, ProductName, Description, Price, ImageUrl, IsAvailable)
VALUES
 (1, N'Trà sữa truyền thống',     N'Hồng trà đậm vị hòa cùng sữa béo nhẹ.',                 45000, N'/images/products/milktea-classic.svg', 1), -- 1
 (1, N'Trà sữa matcha',           N'Matcha xanh thơm, vị chát nhẹ, hậu ngọt.',             52000, N'/images/products/milktea-matcha.svg',  1), -- 2
 (1, N'Trà sữa ô long',           N'Trà ô long rang thơm, kết hợp sữa tươi.',              49000, N'/images/products/milktea-oolong.svg',  1), -- 3
 (1, N'Trà sữa khoai môn',        N'Khoai môn bùi béo, màu tím đặc trưng.',                50000, N'/images/products/milktea-taro.svg',    1), -- 4
 (1, N'Hồng trà sữa trân châu',   N'Hồng trà sữa kèm trân châu đường đen.',                55000, N'/images/products/milktea-pearl.svg',   1), -- 5
 (2, N'Trà đào',                  N'Trà đen ủ lạnh với đào miếng giòn.',                   42000, N'/images/products/tea-peach.svg',       1), -- 6
 (2, N'Trà vải',                  N'Trà xanh thanh mát cùng trái vải.',                    45000, N'/images/products/tea-lychee.svg',      1), -- 7
 (2, N'Trà chanh dây',            N'Vị chua ngọt của chanh dây tươi.',                     40000, N'/images/products/tea-passion.svg',     1), -- 8
 (2, N'Trà dâu tằm',              N'Dâu tằm chua dịu, màu đỏ tím.',                        47000, N'/images/products/tea-berry.svg',       1), -- 9
 (3, N'Cà phê sữa',               N'Cà phê phin đậm đà với sữa đặc.',                      39000, N'/images/products/coffee-milk.svg',     1), -- 10
 (3, N'Cà phê đen',               N'Cà phê phin nguyên chất.',                             32000, N'/images/products/coffee-black.svg',    1), -- 11
 (3, N'Bạc xỉu',                  N'Nhiều sữa, ít cà phê, vị béo ngọt.',                   42000, N'/images/products/coffee-bacxiu.svg',   1), -- 12
 (3, N'Latte',                    N'Espresso cùng sữa nóng đánh mịn.',                     55000, N'/images/products/coffee-latte.svg',    1), -- 13
 (4, N'Trà ô long nguyên chất',   N'Trà ô long thơm hương rang.',                          35000, N'/images/products/tea-oolong.svg',      1), -- 14
 (4, N'Trà xanh lài',             N'Trà xanh ướp hoa lài (món demo không có ảnh).',        35000, NULL,                                   1), -- 15
 (5, N'Matcha đá xay',            N'Matcha xay cùng đá và kem tươi.',                      59000, N'/images/products/ice-matcha.svg',      1), -- 16
 (5, N'Cookies đá xay',           N'Bánh cookies xay cùng sữa và đá.',                     59000, N'/images/products/ice-cookie.svg',      1), -- 17
 (5, N'Socola đá xay',            N'Món tạm ngừng bán (dùng để kiểm thử IsAvailable = 0).', 57000, N'/images/products/ice-choco.svg',       0); -- 18
GO

/* ---------------------------------------------------------------------
   4. Sizes
   --------------------------------------------------------------------- */
INSERT INTO Sizes (SizeName, ExtraPrice, SortOrder, IsActive)
VALUES (N'M', 0, 1, 1),        -- 1: size vừa
       (N'L', 10000, 2, 1);    -- 2: size lớn (+10.000đ)
GO

/* ---------------------------------------------------------------------
   5. Toppings
   --------------------------------------------------------------------- */
INSERT INTO Toppings (ToppingName, Price, IsAvailable)
VALUES (N'Trân châu đen',   8000, 1),   -- 1
       (N'Trân châu trắng', 10000, 1),  -- 2
       (N'Thạch đào',       8000, 1),   -- 3
       (N'Pudding trứng',   10000, 1),  -- 4
       (N'Kem cheese',      12000, 1),  -- 5
       (N'Thạch cà phê',    8000, 1),   -- 6
       (N'Thạch lô hội',    9000, 0);   -- 7 (tạm hết)
GO

/* ---------------------------------------------------------------------
   6. DeliveryPartners
      Lưu ý: chỉ ghi nhận thủ công, KHÔNG tích hợp API của đối tác.
   --------------------------------------------------------------------- */
INSERT INTO DeliveryPartners (PartnerName, PartnerType, ContactPhone, IsActive)
VALUES (N'Nhân viên giao hàng của cửa hàng', 'INTERNAL',    '0901000003', 1),  -- 1
       (N'Grab (cập nhật thủ công)',         'THIRD_PARTY', NULL,         1),  -- 2
       (N'ShopeeFood (cập nhật thủ công)',   'THIRD_PARTY', NULL,         1);  -- 3
GO

/* ---------------------------------------------------------------------
   6a. Kho nguyên liệu (mục 10.1): nhà cung cấp, nguyên liệu, công thức
       Số lượng và định lượng là DỮ LIỆU DEMO, không phải công thức thật.
   --------------------------------------------------------------------- */
INSERT INTO Suppliers (SupplierName, Phone, Address, IsActive)
VALUES (N'Công ty Nguyên liệu Trà Việt (demo)',   '0281000001', N'Quận Tân Bình, TP.HCM', 1),  -- 1
       (N'Nhà phân phối Sữa Miền Nam (demo)',     '0281000002', N'TP. Thủ Đức, TP.HCM',   1),  -- 2
       (N'Cơ sở Bao bì Xanh (demo)',              '0281000003', N'Quận 12, TP.HCM',       1);  -- 3
GO

-- StockQuantity = tồn hiện tại sau các phiếu kho mẫu bên dưới
INSERT INTO Ingredients (IngredientName, Unit, StockQuantity, MinStock, SupplierId, IsActive, UpdatedAt)
VALUES
 (N'Hồng trà (lá trà đen)', N'g',    3000,  500, 1, 1, SYSDATETIME()), -- 1
 (N'Trà xanh',              N'g',    2000,  400, 1, 1, SYSDATETIME()), -- 2
 (N'Trà ô long',            N'g',    2000,  400, 1, 1, SYSDATETIME()), -- 3
 (N'Bột matcha',            N'g',     150,  200, 1, 1, SYSDATETIME()), -- 4 (sắp hết - để demo cảnh báo)
 (N'Bột khoai môn',         N'g',    1000,  200, 1, 1, SYSDATETIME()), -- 5
 (N'Cà phê rang xay',       N'g',    3000,  500, 1, 1, SYSDATETIME()), -- 6
 (N'Sữa đặc',               N'ml',   5000, 1000, 2, 1, SYSDATETIME()), -- 7
 (N'Sữa tươi',              N'ml',  10000, 2000, 2, 1, SYSDATETIME()), -- 8
 (N'Bột kem béo',           N'g',    3000,  500, 2, 1, SYSDATETIME()), -- 9
 (N'Kem tươi (whipping)',   N'ml',   2000,  400, 2, 1, SYSDATETIME()), -- 10
 (N'Đường nước',            N'ml',   5000, 1000, 1, 1, SYSDATETIME()), -- 11
 (N'Đá viên',               N'g',   50000, 10000, NULL, 1, SYSDATETIME()), -- 12
 (N'Đào ngâm',              N'g',    2000,  400, 1, 1, SYSDATETIME()), -- 13
 (N'Vải ngâm',              N'g',    2000,  400, 1, 1, SYSDATETIME()), -- 14
 (N'Cốt chanh dây',         N'ml',   1500,  300, 1, 1, SYSDATETIME()), -- 15
 (N'Mứt dâu tằm',           N'ml',   1500,  300, 1, 1, SYSDATETIME()), -- 16
 (N'Bánh cookies',          N'g',     800,  200, 1, 1, SYSDATETIME()), -- 17
 (N'Bột cacao',             N'g',     500,  100, 1, 1, SYSDATETIME()), -- 18
 (N'Trân châu đen',         N'g',    3000,  500, 1, 1, SYSDATETIME()), -- 19
 (N'Trân châu trắng',       N'g',    2000,  400, 1, 1, SYSDATETIME()), -- 20
 (N'Thạch đào',             N'g',    1500,  300, 1, 1, SYSDATETIME()), -- 21
 (N'Pudding trứng',         N'g',    1500,  300, 1, 1, SYSDATETIME()), -- 22
 (N'Kem cheese',            N'g',    1500,  300, 2, 1, SYSDATETIME()), -- 23
 (N'Thạch cà phê',          N'g',    1500,  300, 1, 1, SYSDATETIME()), -- 24
 (N'Thạch lô hội',          N'g',       0,  300, 1, 1, SYSDATETIME()), -- 25 (hết hàng - topping #7 tạm hết)
 (N'Ly nhựa size M',        N'cái',   500,  100, 3, 1, SYSDATETIME()), -- 26
 (N'Ly nhựa size L',        N'cái',   300,  100, 3, 1, SYSDATETIME()), -- 27
 (N'Nắp + ống hút',         N'bộ',    800,  200, 3, 1, SYSDATETIME()); -- 28
GO

-- Topping nào dùng nguyên liệu nào (định lượng cho 1 phần topping)
UPDATE Toppings SET IngredientId = 19, IngredientQuantity = 50 WHERE ToppingId = 1;  -- Trân châu đen
UPDATE Toppings SET IngredientId = 20, IngredientQuantity = 50 WHERE ToppingId = 2;  -- Trân châu trắng
UPDATE Toppings SET IngredientId = 21, IngredientQuantity = 40 WHERE ToppingId = 3;  -- Thạch đào
UPDATE Toppings SET IngredientId = 22, IngredientQuantity = 50 WHERE ToppingId = 4;  -- Pudding trứng
UPDATE Toppings SET IngredientId = 23, IngredientQuantity = 30 WHERE ToppingId = 5;  -- Kem cheese
UPDATE Toppings SET IngredientId = 24, IngredientQuantity = 40 WHERE ToppingId = 6;  -- Thạch cà phê
UPDATE Toppings SET IngredientId = 25, IngredientQuantity = 40 WHERE ToppingId = 7;  -- Thạch lô hội
GO

-- Công thức size M (SizeId = 1): định lượng cho 1 ly
DECLARE @r TABLE (ProductId INT, IngredientId INT, Quantity DECIMAL(10,2));
INSERT INTO @r (ProductId, IngredientId, Quantity) VALUES
 -- 1 Trà sữa truyền thống
 (1, 1, 8), (1, 9, 30), (1, 7, 20), (1, 11, 20), (1, 12, 150),
 -- 2 Trà sữa matcha
 (2, 4, 15), (2, 9, 25), (2, 8, 80), (2, 11, 20), (2, 12, 150),
 -- 3 Trà sữa ô long
 (3, 3, 8), (3, 8, 100), (3, 11, 20), (3, 12, 150),
 -- 4 Trà sữa khoai môn
 (4, 5, 25), (4, 9, 25), (4, 8, 60), (4, 11, 15), (4, 12, 150),
 -- 5 Hồng trà sữa trân châu (đã gồm trân châu trong ly)
 (5, 1, 8), (5, 9, 30), (5, 7, 20), (5, 19, 50), (5, 12, 150),
 -- 6 Trà đào
 (6, 1, 6), (6, 13, 60), (6, 11, 25), (6, 12, 180),
 -- 7 Trà vải
 (7, 2, 6), (7, 14, 60), (7, 11, 25), (7, 12, 180),
 -- 8 Trà chanh dây
 (8, 2, 6), (8, 15, 30), (8, 11, 30), (8, 12, 180),
 -- 9 Trà dâu tằm
 (9, 2, 6), (9, 16, 35), (9, 11, 15), (9, 12, 180),
 -- 10 Cà phê sữa
 (10, 6, 20), (10, 7, 30), (10, 12, 150),
 -- 11 Cà phê đen
 (11, 6, 20), (11, 11, 15), (11, 12, 150),
 -- 12 Bạc xỉu
 (12, 6, 10), (12, 7, 30), (12, 8, 60), (12, 12, 150),
 -- 13 Latte
 (13, 6, 18), (13, 8, 150), (13, 12, 120),
 -- 14 Trà ô long nguyên chất
 (14, 3, 8), (14, 12, 180),
 -- 15 Trà xanh lài
 (15, 2, 8), (15, 12, 180),
 -- 16 Matcha đá xay
 (16, 4, 15), (16, 8, 100), (16, 11, 25), (16, 10, 30), (16, 12, 200),
 -- 17 Cookies đá xay
 (17, 17, 30), (17, 8, 100), (17, 11, 20), (17, 10, 30), (17, 12, 200),
 -- 18 Socola đá xay
 (18, 18, 20), (18, 8, 100), (18, 11, 25), (18, 10, 30), (18, 12, 200);

-- Size M: theo bảng trên + 1 ly M + 1 bộ nắp/ống hút
INSERT INTO ProductRecipes (ProductId, SizeId, IngredientId, Quantity)
SELECT ProductId, 1, IngredientId, Quantity FROM @r;
INSERT INTO ProductRecipes (ProductId, SizeId, IngredientId, Quantity)
SELECT ProductId, 1, 26, 1 FROM Products;
INSERT INTO ProductRecipes (ProductId, SizeId, IngredientId, Quantity)
SELECT ProductId, 1, 28, 1 FROM Products;

-- Size L: định lượng = size M x 1,3 (làm tròn) + 1 ly L + 1 bộ nắp/ống hút
INSERT INTO ProductRecipes (ProductId, SizeId, IngredientId, Quantity)
SELECT ProductId, 2, IngredientId, ROUND(Quantity * 1.3, 0) FROM @r;
INSERT INTO ProductRecipes (ProductId, SizeId, IngredientId, Quantity)
SELECT ProductId, 2, 27, 1 FROM Products;
INSERT INTO ProductRecipes (ProductId, SizeId, IngredientId, Quantity)
SELECT ProductId, 2, 28, 1 FROM Products;
GO

-- Phiếu nhập kho đầu kỳ (8 ngày trước) cho mọi nguyên liệu
DECLARE @openAt DATETIME2 = DATEADD(DAY, -8, CAST(CAST(SYSDATETIME() AS DATE) AS DATETIME2));
INSERT INTO InventoryTransactions (IngredientId, TransactionType, Quantity, StockAfter, UnitCost, SupplierId, Reason, CreatedBy, CreatedAt)
SELECT IngredientId, 'IMPORT',
       CASE IngredientId WHEN 4 THEN 1000 WHEN 25 THEN 500 ELSE StockQuantity END,
       CASE IngredientId WHEN 4 THEN 1000 WHEN 25 THEN 500 ELSE StockQuantity END,
       NULL, SupplierId, N'Nhập kho đầu kỳ', N'admin', @openAt
FROM Ingredients;

-- 2 phiếu điều chỉnh (kiểm kê) để có dữ liệu demo "sắp hết" và "hết hàng"
INSERT INTO InventoryTransactions (IngredientId, TransactionType, Quantity, StockAfter, Reason, CreatedBy, CreatedAt)
VALUES (4,  'ADJUST', -850, 150, N'Kiểm kê: đã dùng cho pha chế trước khi áp dụng trừ kho tự động', N'admin', DATEADD(DAY, 6, @openAt)),
       (25, 'ADJUST', -500,   0, N'Hủy do hết hạn sử dụng', N'admin', DATEADD(DAY, 7, @openAt));
GO

/* ---------------------------------------------------------------------
   7. Đơn hàng mẫu (trải trong 7 ngày gần nhất để báo cáo có số liệu)
      UnitPrice = BasePrice + SizeExtraPrice + ToppingPrice
      TotalAmount được cập nhật lại ở cuối script = SUM(LineTotal)
   --------------------------------------------------------------------- */
DECLARE @today DATETIME2 = CAST(CAST(SYSDATETIME() AS DATE) AS DATETIME2);
DECLARE @o BIGINT, @d BIGINT;

/* ---- Đơn 1: 6 ngày trước, khách có tài khoản, giao hàng, HOÀN TẤT ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (3, N'Nguyễn Văn A', '0900000000', N'475A Điện Biên Phủ, Bình Thạnh, TP. Hồ Chí Minh', 'DELIVERY',
        DATEADD(MINUTE, 615, DATEADD(DAY, -6, @today)), 'COMPLETED', 0, NULL, DATEADD(MINUTE, 670, DATEADD(DAY, -6, @today)));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 1, 2, 45000, N'M', 0, 'NORMAL', 70, 8000, 53000);
SET @d = SCOPE_IDENTITY();
INSERT INTO OrderDetailToppings (OrderDetailId, ToppingId, ToppingName, Price) VALUES (@d, 1, N'Trân châu đen', 8000);
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 6, 1, 42000, N'L', 10000, 'LESS', 50, 0, 52000);
INSERT INTO Deliveries (OrderId, PartnerId, TrackingCode, ShippingFee, Status, HandedOverAt, CompletedAt)
VALUES (@o, 1, NULL, 15000, 'DELIVERED', DATEADD(MINUTE, 645, DATEADD(DAY, -6, @today)), DATEADD(MINUTE, 670, DATEADD(DAY, -6, @today)));
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL,         'PENDING',    N'Khách hàng', DATEADD(MINUTE, 615, DATEADD(DAY, -6, @today))),
 (@o, 'PENDING',    'CONFIRMED',  N'staff',      DATEADD(MINUTE, 618, DATEADD(DAY, -6, @today))),
 (@o, 'CONFIRMED',  'PREPARING',  N'staff',      DATEADD(MINUTE, 620, DATEADD(DAY, -6, @today))),
 (@o, 'PREPARING',  'READY',      N'staff',      DATEADD(MINUTE, 635, DATEADD(DAY, -6, @today))),
 (@o, 'READY',      'DELIVERING', N'staff',      DATEADD(MINUTE, 645, DATEADD(DAY, -6, @today))),
 (@o, 'DELIVERING', 'COMPLETED',  N'staff',      DATEADD(MINUTE, 670, DATEADD(DAY, -6, @today)));

/* ---- Đơn 2: 5 ngày trước, khách vãng lai, nhận tại quầy, HOÀN TẤT ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (NULL, N'Trần Thị B', '0911111111', N'Nhận tại cửa hàng', 'PICKUP',
        DATEADD(MINUTE, 870, DATEADD(DAY, -5, @today)), 'COMPLETED', 0, NULL, DATEADD(MINUTE, 895, DATEADD(DAY, -5, @today)));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 10, 1, 39000, N'M', 0, 'NORMAL', 100, 0, 39000),
       (@o, 12, 1, 42000, N'L', 10000, 'NORMAL', 70, 0, 52000);
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL,        'PENDING',   N'Khách hàng', DATEADD(MINUTE, 870, DATEADD(DAY, -5, @today))),
 (@o, 'PENDING',   'CONFIRMED', N'staff',      DATEADD(MINUTE, 872, DATEADD(DAY, -5, @today))),
 (@o, 'CONFIRMED', 'PREPARING', N'staff',      DATEADD(MINUTE, 875, DATEADD(DAY, -5, @today))),
 (@o, 'PREPARING', 'READY',     N'staff',      DATEADD(MINUTE, 885, DATEADD(DAY, -5, @today))),
 (@o, 'READY',     'COMPLETED', N'staff',      DATEADD(MINUTE, 895, DATEADD(DAY, -5, @today)));

/* ---- Đơn 3: 4 ngày trước, ĐÃ HỦY (không tính doanh thu) ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, CancelReason, UpdatedAt)
VALUES (NULL, N'Lê Văn C', '0922222222', N'12 Nguyễn Văn Bảo, Gò Vấp, TP. Hồ Chí Minh', 'DELIVERY',
        DATEADD(MINUTE, 540, DATEADD(DAY, -4, @today)), 'CANCELLED', 0, NULL, N'Khách gọi điện đổi ý', DATEADD(MINUTE, 548, DATEADD(DAY, -4, @today)));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 2, 1, 52000, N'M', 0, 'NORMAL', 50, 0, 52000);
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt, Note) VALUES
 (@o, NULL,      'PENDING',   N'Khách hàng', DATEADD(MINUTE, 540, DATEADD(DAY, -4, @today)), NULL),
 (@o, 'PENDING', 'CANCELLED', N'staff',      DATEADD(MINUTE, 548, DATEADD(DAY, -4, @today)), N'Khách gọi điện đổi ý');

/* ---- Đơn 4: 3 ngày trước, khách có tài khoản, giao hàng, HOÀN TẤT ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (3, N'Nguyễn Văn A', '0900000000', N'475A Điện Biên Phủ, Bình Thạnh, TP. Hồ Chí Minh', 'DELIVERY',
        DATEADD(MINUTE, 1005, DATEADD(DAY, -3, @today)), 'COMPLETED', 0, N'Giao giờ hành chính', DATEADD(MINUTE, 1060, DATEADD(DAY, -3, @today)));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 7, 3, 45000, N'M', 0, 'LESS', 50, 8000, 53000);
SET @d = SCOPE_IDENTITY();
INSERT INTO OrderDetailToppings (OrderDetailId, ToppingId, ToppingName, Price) VALUES (@d, 3, N'Thạch đào', 8000);
INSERT INTO Deliveries (OrderId, PartnerId, TrackingCode, ShippingFee, Status, HandedOverAt, CompletedAt)
VALUES (@o, 2, 'GF-DEMO-0004', 18000, 'DELIVERED', DATEADD(MINUTE, 1035, DATEADD(DAY, -3, @today)), DATEADD(MINUTE, 1060, DATEADD(DAY, -3, @today)));
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL,         'PENDING',    N'Khách hàng', DATEADD(MINUTE, 1005, DATEADD(DAY, -3, @today))),
 (@o, 'PENDING',    'CONFIRMED',  N'staff',      DATEADD(MINUTE, 1008, DATEADD(DAY, -3, @today))),
 (@o, 'CONFIRMED',  'PREPARING',  N'staff',      DATEADD(MINUTE, 1010, DATEADD(DAY, -3, @today))),
 (@o, 'PREPARING',  'READY',      N'staff',      DATEADD(MINUTE, 1025, DATEADD(DAY, -3, @today))),
 (@o, 'READY',      'DELIVERING', N'staff',      DATEADD(MINUTE, 1035, DATEADD(DAY, -3, @today))),
 (@o, 'DELIVERING', 'COMPLETED',  N'staff',      DATEADD(MINUTE, 1060, DATEADD(DAY, -3, @today)));

/* ---- Đơn 5: 2 ngày trước, nhận tại quầy, HOÀN TẤT ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (NULL, N'Phạm Thị D', '0933333333', N'Nhận tại cửa hàng', 'PICKUP',
        DATEADD(MINUTE, 680, DATEADD(DAY, -2, @today)), 'COMPLETED', 0, NULL, DATEADD(MINUTE, 700, DATEADD(DAY, -2, @today)));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 16, 2, 59000, N'L', 10000, 'NORMAL', 70, 12000, 81000);
SET @d = SCOPE_IDENTITY();
INSERT INTO OrderDetailToppings (OrderDetailId, ToppingId, ToppingName, Price) VALUES (@d, 5, N'Kem cheese', 12000);
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL,        'PENDING',   N'Khách hàng', DATEADD(MINUTE, 680, DATEADD(DAY, -2, @today))),
 (@o, 'PENDING',   'CONFIRMED', N'staff',      DATEADD(MINUTE, 682, DATEADD(DAY, -2, @today))),
 (@o, 'CONFIRMED', 'PREPARING', N'staff',      DATEADD(MINUTE, 684, DATEADD(DAY, -2, @today))),
 (@o, 'PREPARING', 'READY',     N'staff',      DATEADD(MINUTE, 695, DATEADD(DAY, -2, @today))),
 (@o, 'READY',     'COMPLETED', N'staff',      DATEADD(MINUTE, 700, DATEADD(DAY, -2, @today)));

/* ---- Đơn 6: hôm qua, giao hàng, HOÀN TẤT ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (NULL, N'Hoàng Văn E', '0944444444', N'88 Lê Văn Việt, Thủ Đức, TP. Hồ Chí Minh', 'DELIVERY',
        DATEADD(MINUTE, 1145, DATEADD(DAY, -1, @today)), 'COMPLETED', 0, NULL, DATEADD(MINUTE, 1200, DATEADD(DAY, -1, @today)));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 5, 1, 55000, N'M', 0, 'NORMAL', 70, 0, 55000),
       (@o, 11, 2, 32000, N'M', 0, 'NONE', 0, 0, 32000);
INSERT INTO Deliveries (OrderId, PartnerId, TrackingCode, ShippingFee, Status, HandedOverAt, CompletedAt)
VALUES (@o, 3, 'SF-DEMO-0006', 20000, 'DELIVERED', DATEADD(MINUTE, 1170, DATEADD(DAY, -1, @today)), DATEADD(MINUTE, 1200, DATEADD(DAY, -1, @today)));
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL,         'PENDING',    N'Khách hàng', DATEADD(MINUTE, 1145, DATEADD(DAY, -1, @today))),
 (@o, 'PENDING',    'CONFIRMED',  N'staff',      DATEADD(MINUTE, 1147, DATEADD(DAY, -1, @today))),
 (@o, 'CONFIRMED',  'PREPARING',  N'staff',      DATEADD(MINUTE, 1150, DATEADD(DAY, -1, @today))),
 (@o, 'PREPARING',  'READY',      N'staff',      DATEADD(MINUTE, 1160, DATEADD(DAY, -1, @today))),
 (@o, 'READY',      'DELIVERING', N'staff',      DATEADD(MINUTE, 1170, DATEADD(DAY, -1, @today))),
 (@o, 'DELIVERING', 'COMPLETED',  N'staff',      DATEADD(MINUTE, 1200, DATEADD(DAY, -1, @today)));

/* ---- Đơn 7: hôm nay (60 phút trước), khách có tài khoản, HOÀN TẤT ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (3, N'Nguyễn Văn A', '0900000000', N'Nhận tại cửa hàng', 'PICKUP',
        DATEADD(MINUTE, -60, SYSDATETIME()), 'COMPLETED', 0, NULL, DATEADD(MINUTE, -35, SYSDATETIME()));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 13, 1, 55000, N'M', 0, 'NORMAL', 30, 0, 55000),
       (@o, 14, 1, 35000, N'M', 0, 'NONE', 0, 0, 35000);
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL,        'PENDING',   N'Khách hàng', DATEADD(MINUTE, -60, SYSDATETIME())),
 (@o, 'PENDING',   'CONFIRMED', N'staff',      DATEADD(MINUTE, -58, SYSDATETIME())),
 (@o, 'CONFIRMED', 'PREPARING', N'staff',      DATEADD(MINUTE, -55, SYSDATETIME())),
 (@o, 'PREPARING', 'READY',     N'staff',      DATEADD(MINUTE, -45, SYSDATETIME())),
 (@o, 'READY',     'COMPLETED', N'staff',      DATEADD(MINUTE, -35, SYSDATETIME()));

/* ---- Đơn 8: hôm nay (40 phút trước), ĐÃ XÁC NHẬN ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (NULL, N'Võ Thị F', '0955555555', N'20 Võ Oanh, Bình Thạnh, TP. Hồ Chí Minh', 'DELIVERY',
        DATEADD(MINUTE, -40, SYSDATETIME()), 'CONFIRMED', 0, NULL, DATEADD(MINUTE, -38, SYSDATETIME()));
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 4, 1, 50000, N'M', 0, 'NORMAL', 70, 10000, 60000);
SET @d = SCOPE_IDENTITY();
INSERT INTO OrderDetailToppings (OrderDetailId, ToppingId, ToppingName, Price) VALUES (@d, 4, N'Pudding trứng', 10000);
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 8, 1, 40000, N'M', 0, 'LESS', 50, 0, 40000);
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL,      'PENDING',   N'Khách hàng', DATEADD(MINUTE, -40, SYSDATETIME())),
 (@o, 'PENDING', 'CONFIRMED', N'staff',      DATEADD(MINUTE, -38, SYSDATETIME()));

/* ---- Đơn 9: hôm nay (10 phút trước), CHỜ XÁC NHẬN ---- */
INSERT INTO Orders (UserId, CustomerName, Phone, DeliveryAddress, DeliveryMethod, OrderDate, Status, TotalAmount, Note, UpdatedAt)
VALUES (NULL, N'Đỗ Văn G', '0966666666', N'5 Nguyễn Gia Trí, Bình Thạnh, TP. Hồ Chí Minh', 'DELIVERY',
        DATEADD(MINUTE, -10, SYSDATETIME()), 'PENDING', 0, N'Ít đá, ít đường', NULL);
SET @o = SCOPE_IDENTITY();
INSERT INTO OrderDetails (OrderId, ProductId, Quantity, BasePrice, SizeName, SizeExtraPrice, IceLevel, SugarLevel, ToppingPrice, UnitPrice)
VALUES (@o, 3, 2, 49000, N'L', 10000, 'LESS', 30, 10000, 69000);
SET @d = SCOPE_IDENTITY();
INSERT INTO OrderDetailToppings (OrderDetailId, ToppingId, ToppingName, Price) VALUES (@d, 2, N'Trân châu trắng', 10000);
INSERT INTO OrderStatusHistory (OrderId, FromStatus, ToStatus, ChangedBy, ChangedAt) VALUES
 (@o, NULL, 'PENDING', N'Khách hàng', DATEADD(MINUTE, -10, SYSDATETIME()));
GO

/* ---------------------------------------------------------------------
   7a. Gán SizeId cho chi tiết đơn mẫu (theo tên size đã lưu)
       Ghi chú: các đơn mẫu được coi là tạo TRƯỚC khi áp dụng trừ kho tự động,
       nên không có phiếu xuất kho. Đơn mới chuyển sang "Đang pha chế" sẽ trừ kho.
   --------------------------------------------------------------------- */
UPDATE od SET od.SizeId = s.SizeId
FROM OrderDetails od JOIN Sizes s ON s.SizeName = od.SizeName;
GO

/* ---------------------------------------------------------------------
   8. Tính lại TotalAmount = tổng LineTotal của từng đơn
   --------------------------------------------------------------------- */
UPDATE o
SET    o.TotalAmount = ISNULL(x.Total, 0)
FROM   Orders o
LEFT JOIN (SELECT OrderId, SUM(LineTotal) AS Total
           FROM OrderDetails GROUP BY OrderId) x ON x.OrderId = o.OrderId;
GO

PRINT N'Đã nạp dữ liệu mẫu: 3 tài khoản, 5 danh mục, 18 sản phẩm, 2 size, 7 topping, 3 đối tác giao, 3 nhà cung cấp, 28 nguyên liệu, công thức 18 món x 2 size, 9 đơn hàng.';
GO
