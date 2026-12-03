/* =====================================================================
   01_create_schema.sql  (Người 2 - Database)
   Mục đích : Tạo toàn bộ bảng, khóa chính, khóa ngoại, CHECK constraint.
   Database : PHUCLONG (SQL Server 2019/2022)

   - 4 bảng bắt buộc của MVP: Categories, Products, Orders, OrderDetails
     (giữ đúng tên bảng/cột trong tài liệu, chỉ BỔ SUNG cột mới cho
      size/đá/đường/topping, phương thức giao và tài khoản).
   - Các bảng mở rộng: Users, Sizes, Toppings, OrderDetailToppings,
     OrderStatusHistory, DeliveryPartners, Deliveries.
   - Mục 10.1 kế hoạch (tồn kho & công thức pha chế): Suppliers,
     Ingredients, ProductRecipes, InventoryTransactions.

   LƯU Ý: Script có xóa bảng cũ (DROP TABLE IF EXISTS) để chạy lại được
   khi cài mới. KHÔNG chạy lại trên database đang có dữ liệu thật vì sẽ
   mất toàn bộ dữ liệu.
   ===================================================================== */
USE PHUCLONG;
GO

-- Bắt buộc khi bảng có cột tính toán (LineTotal) và index (SSMS mặc định đã ON)
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* ---------- Xóa bảng cũ theo thứ tự ngược khóa ngoại ---------- */
DROP TABLE IF EXISTS Deliveries;
DROP TABLE IF EXISTS DeliveryPartners;
DROP TABLE IF EXISTS OrderStatusHistory;
DROP TABLE IF EXISTS InventoryTransactions;
DROP TABLE IF EXISTS ProductRecipes;
DROP TABLE IF EXISTS OrderDetailToppings;
DROP TABLE IF EXISTS OrderDetails;
DROP TABLE IF EXISTS Orders;
DROP TABLE IF EXISTS Toppings;
DROP TABLE IF EXISTS Ingredients;
DROP TABLE IF EXISTS Suppliers;
DROP TABLE IF EXISTS Sizes;
DROP TABLE IF EXISTS Products;
DROP TABLE IF EXISTS Categories;
DROP TABLE IF EXISTS Users;
GO

/* =====================================================================
   1. Users - tài khoản (khách hàng, nhân viên, quản lý)
   ===================================================================== */
CREATE TABLE Users (
    UserId       INT IDENTITY(1,1) PRIMARY KEY,
    Username     VARCHAR(50)   NOT NULL,
    PasswordHash VARCHAR(100)  NOT NULL,          -- BCrypt, không lưu mật khẩu thô
    FullName     NVARCHAR(120) NOT NULL,
    Phone        VARCHAR(20)   NULL,
    Email        VARCHAR(120)  NULL,
    Address      NVARCHAR(500) NULL,
    Role         VARCHAR(20)   NOT NULL CONSTRAINT DF_Users_Role DEFAULT 'CUSTOMER',
    IsActive     BIT           NOT NULL CONSTRAINT DF_Users_IsActive DEFAULT 1,
    CreatedAt    DATETIME2     NOT NULL CONSTRAINT DF_Users_CreatedAt DEFAULT SYSDATETIME(),
    CONSTRAINT UQ_Users_Username UNIQUE (Username),
    CONSTRAINT CK_Users_Role CHECK (Role IN ('CUSTOMER','STAFF','MANAGER'))
);
GO

/* =====================================================================
   2. Categories - danh mục sản phẩm (bảng bắt buộc)
   ===================================================================== */
CREATE TABLE Categories (
    CategoryId   INT IDENTITY(1,1) PRIMARY KEY,
    CategoryName NVARCHAR(100) NOT NULL,
    Description  NVARCHAR(500) NULL,
    IsActive     BIT NOT NULL CONSTRAINT DF_Categories_IsActive DEFAULT 1
);
GO

/* =====================================================================
   3. Products - sản phẩm (bảng bắt buộc)
   ===================================================================== */
CREATE TABLE Products (
    ProductId   INT IDENTITY(1,1) PRIMARY KEY,
    CategoryId  INT NOT NULL,
    ProductName NVARCHAR(150)  NOT NULL,
    Description NVARCHAR(1000) NULL,
    Price       DECIMAL(12,2)  NOT NULL,
    ImageUrl    NVARCHAR(500)  NULL,
    IsAvailable BIT NOT NULL CONSTRAINT DF_Products_IsAvailable DEFAULT 1,
    CONSTRAINT FK_Products_Categories
        FOREIGN KEY (CategoryId) REFERENCES Categories(CategoryId),
    CONSTRAINT CK_Products_Price CHECK (Price >= 0)
);
GO

/* =====================================================================
   4. Sizes - kích cỡ ly và phụ thu
   ===================================================================== */
CREATE TABLE Sizes (
    SizeId     INT IDENTITY(1,1) PRIMARY KEY,
    SizeName   NVARCHAR(20)  NOT NULL,
    ExtraPrice DECIMAL(12,2) NOT NULL CONSTRAINT DF_Sizes_ExtraPrice DEFAULT 0,
    SortOrder  INT           NOT NULL CONSTRAINT DF_Sizes_SortOrder DEFAULT 0,
    IsActive   BIT           NOT NULL CONSTRAINT DF_Sizes_IsActive DEFAULT 1,
    CONSTRAINT UQ_Sizes_SizeName UNIQUE (SizeName),
    CONSTRAINT CK_Sizes_ExtraPrice CHECK (ExtraPrice >= 0)
);
GO

/* =====================================================================
   4a. Suppliers - nhà cung cấp nguyên liệu (mục 10.1)
   ===================================================================== */
CREATE TABLE Suppliers (
    SupplierId   INT IDENTITY(1,1) PRIMARY KEY,
    SupplierName NVARCHAR(150) NOT NULL,
    Phone        VARCHAR(20)   NULL,
    Address      NVARCHAR(500) NULL,
    IsActive     BIT           NOT NULL CONSTRAINT DF_Suppliers_IsActive DEFAULT 1
);
GO

/* =====================================================================
   4b. Ingredients - nguyên liệu trong kho (mục 10.1)
       StockQuantity: tồn hiện tại; MinStock: mức tồn tối thiểu để cảnh báo.
       Mọi thay đổi tồn kho đều phải đi kèm 1 dòng InventoryTransactions.
   ===================================================================== */
CREATE TABLE Ingredients (
    IngredientId   INT IDENTITY(1,1) PRIMARY KEY,
    IngredientName NVARCHAR(100) NOT NULL,
    Unit           NVARCHAR(20)  NOT NULL,             -- g, ml, cái...
    StockQuantity  DECIMAL(12,2) NOT NULL CONSTRAINT DF_Ingredients_Stock DEFAULT 0,
    MinStock       DECIMAL(12,2) NOT NULL CONSTRAINT DF_Ingredients_MinStock DEFAULT 0,
    SupplierId     INT           NULL,
    IsActive       BIT           NOT NULL CONSTRAINT DF_Ingredients_IsActive DEFAULT 1,
    UpdatedAt      DATETIME2     NULL,
    CONSTRAINT UQ_Ingredients_Name UNIQUE (IngredientName),
    CONSTRAINT FK_Ingredients_Suppliers
        FOREIGN KEY (SupplierId) REFERENCES Suppliers(SupplierId),
    CONSTRAINT CK_Ingredients_Stock CHECK (StockQuantity >= 0),   -- không cho tồn âm
    CONSTRAINT CK_Ingredients_MinStock CHECK (MinStock >= 0)
);
GO

/* =====================================================================
   5. Toppings - topping thêm vào ly
      IngredientId/IngredientQuantity: nguyên liệu bị trừ cho 1 phần topping
      (để trống = topping không quản lý tồn kho).
   ===================================================================== */
CREATE TABLE Toppings (
    ToppingId          INT IDENTITY(1,1) PRIMARY KEY,
    ToppingName        NVARCHAR(100) NOT NULL,
    Price              DECIMAL(12,2) NOT NULL,
    IsAvailable        BIT NOT NULL CONSTRAINT DF_Toppings_IsAvailable DEFAULT 1,
    IngredientId       INT           NULL,
    IngredientQuantity DECIMAL(10,2) NULL,
    CONSTRAINT CK_Toppings_Price CHECK (Price >= 0),
    CONSTRAINT FK_Toppings_Ingredients
        FOREIGN KEY (IngredientId) REFERENCES Ingredients(IngredientId),
    CONSTRAINT CK_Toppings_IngredientQty CHECK
        (IngredientId IS NULL OR (IngredientQuantity IS NOT NULL AND IngredientQuantity > 0))
);
GO

/* =====================================================================
   5a. ProductRecipes - công thức pha chế: định lượng từng nguyên liệu
       cho 1 ly của 1 sản phẩm theo từng size (mục 10.1)
   ===================================================================== */
CREATE TABLE ProductRecipes (
    RecipeId     INT IDENTITY(1,1) PRIMARY KEY,
    ProductId    INT           NOT NULL,
    SizeId       INT           NOT NULL,
    IngredientId INT           NOT NULL,
    Quantity     DECIMAL(10,2) NOT NULL,
    CONSTRAINT FK_ProductRecipes_Products
        FOREIGN KEY (ProductId) REFERENCES Products(ProductId),
    CONSTRAINT FK_ProductRecipes_Sizes
        FOREIGN KEY (SizeId) REFERENCES Sizes(SizeId),
    CONSTRAINT FK_ProductRecipes_Ingredients
        FOREIGN KEY (IngredientId) REFERENCES Ingredients(IngredientId),
    CONSTRAINT UQ_ProductRecipes UNIQUE (ProductId, SizeId, IngredientId),
    CONSTRAINT CK_ProductRecipes_Quantity CHECK (Quantity > 0)
);
GO

/* =====================================================================
   6. Orders - đơn hàng (bảng bắt buộc)
      Bổ sung: UserId (nếu khách đã đăng nhập), DeliveryMethod,
               CancelReason, UpdatedAt
   ===================================================================== */
CREATE TABLE Orders (
    OrderId         BIGINT IDENTITY(1,1) PRIMARY KEY,
    UserId          INT            NULL,
    CustomerName    NVARCHAR(120)  NOT NULL,
    Phone           VARCHAR(20)    NOT NULL,
    DeliveryAddress NVARCHAR(500)  NOT NULL,
    DeliveryMethod  VARCHAR(20)    NOT NULL CONSTRAINT DF_Orders_DeliveryMethod DEFAULT 'DELIVERY',
    OrderDate       DATETIME2      NOT NULL CONSTRAINT DF_Orders_OrderDate DEFAULT SYSDATETIME(),
    Status          VARCHAR(30)    NOT NULL CONSTRAINT DF_Orders_Status DEFAULT 'PENDING',
    TotalAmount     DECIMAL(12,2)  NOT NULL,
    Note            NVARCHAR(500)  NULL,
    CancelReason    NVARCHAR(500)  NULL,
    UpdatedAt       DATETIME2      NULL,
    CONSTRAINT FK_Orders_Users
        FOREIGN KEY (UserId) REFERENCES Users(UserId),
    CONSTRAINT CK_Orders_TotalAmount CHECK (TotalAmount >= 0),
    CONSTRAINT CK_Orders_Status CHECK
        (Status IN ('PENDING','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED')),
    CONSTRAINT CK_Orders_DeliveryMethod CHECK (DeliveryMethod IN ('DELIVERY','PICKUP'))
);
GO
CREATE INDEX IX_Orders_Status_OrderDate ON Orders(Status, OrderDate DESC);
CREATE INDEX IX_Orders_UserId ON Orders(UserId);
GO

/* =====================================================================
   7. OrderDetails - chi tiết đơn (bảng bắt buộc)
      UnitPrice = BasePrice + SizeExtraPrice + ToppingPrice (giá 1 ly
      tại thời điểm đặt). LineTotal là cột tính toán PERSISTED.
   ===================================================================== */
CREATE TABLE OrderDetails (
    OrderDetailId  BIGINT IDENTITY(1,1) PRIMARY KEY,
    OrderId        BIGINT        NOT NULL,
    ProductId      INT           NOT NULL,
    Quantity       INT           NOT NULL,
    BasePrice      DECIMAL(12,2) NOT NULL CONSTRAINT DF_OrderDetails_BasePrice DEFAULT 0,
    SizeId         INT           NULL,                 -- để tra công thức theo size khi trừ kho
    SizeName       NVARCHAR(20)  NULL,
    SizeExtraPrice DECIMAL(12,2) NOT NULL CONSTRAINT DF_OrderDetails_SizeExtra DEFAULT 0,
    IceLevel       VARCHAR(20)   NULL,
    SugarLevel     INT           NULL,
    ToppingPrice   DECIMAL(12,2) NOT NULL CONSTRAINT DF_OrderDetails_ToppingPrice DEFAULT 0,
    UnitPrice      DECIMAL(12,2) NOT NULL,
    LineTotal      AS (Quantity * UnitPrice) PERSISTED,
    CONSTRAINT FK_OrderDetails_Orders
        FOREIGN KEY (OrderId) REFERENCES Orders(OrderId),
    CONSTRAINT FK_OrderDetails_Products
        FOREIGN KEY (ProductId) REFERENCES Products(ProductId),
    CONSTRAINT FK_OrderDetails_Sizes
        FOREIGN KEY (SizeId) REFERENCES Sizes(SizeId),
    CONSTRAINT CK_OrderDetails_Quantity CHECK (Quantity > 0),
    CONSTRAINT CK_OrderDetails_UnitPrice CHECK (UnitPrice >= 0),
    CONSTRAINT CK_OrderDetails_IceLevel CHECK
        (IceLevel IS NULL OR IceLevel IN ('NONE','LESS','NORMAL','MORE')),
    CONSTRAINT CK_OrderDetails_SugarLevel CHECK
        (SugarLevel IS NULL OR SugarLevel IN (0,30,50,70,100))
);
GO
CREATE INDEX IX_OrderDetails_OrderId ON OrderDetails(OrderId);
GO

/* =====================================================================
   8. OrderDetailToppings - topping của từng dòng chi tiết
      Lưu tên + giá topping tại thời điểm đặt.
   ===================================================================== */
CREATE TABLE OrderDetailToppings (
    OrderDetailToppingId BIGINT IDENTITY(1,1) PRIMARY KEY,
    OrderDetailId        BIGINT        NOT NULL,
    ToppingId            INT           NOT NULL,
    ToppingName          NVARCHAR(100) NOT NULL,
    Price                DECIMAL(12,2) NOT NULL,
    CONSTRAINT FK_ODT_OrderDetails
        FOREIGN KEY (OrderDetailId) REFERENCES OrderDetails(OrderDetailId),
    CONSTRAINT FK_ODT_Toppings
        FOREIGN KEY (ToppingId) REFERENCES Toppings(ToppingId),
    CONSTRAINT CK_ODT_Price CHECK (Price >= 0)
);
GO

/* =====================================================================
   9. OrderStatusHistory - nhật ký đổi trạng thái (ai, lúc nào)
   ===================================================================== */
CREATE TABLE OrderStatusHistory (
    HistoryId  BIGINT IDENTITY(1,1) PRIMARY KEY,
    OrderId    BIGINT        NOT NULL,
    FromStatus VARCHAR(30)   NULL,
    ToStatus   VARCHAR(30)   NOT NULL,
    ChangedBy  NVARCHAR(100) NOT NULL,
    ChangedAt  DATETIME2     NOT NULL CONSTRAINT DF_OSH_ChangedAt DEFAULT SYSDATETIME(),
    Note       NVARCHAR(500) NULL,
    CONSTRAINT FK_OSH_Orders
        FOREIGN KEY (OrderId) REFERENCES Orders(OrderId)
);
GO
CREATE INDEX IX_OSH_OrderId ON OrderStatusHistory(OrderId);
GO

/* =====================================================================
   10. DeliveryPartners - đối tác/đơn vị giao hàng (cập nhật thủ công)
   ===================================================================== */
CREATE TABLE DeliveryPartners (
    PartnerId    INT IDENTITY(1,1) PRIMARY KEY,
    PartnerName  NVARCHAR(100) NOT NULL,
    PartnerType  VARCHAR(20)   NOT NULL CONSTRAINT DF_DP_PartnerType DEFAULT 'INTERNAL',
    ContactPhone VARCHAR(20)   NULL,
    IsActive     BIT           NOT NULL CONSTRAINT DF_DP_IsActive DEFAULT 1,
    CONSTRAINT CK_DP_PartnerType CHECK (PartnerType IN ('INTERNAL','THIRD_PARTY'))
);
GO

/* =====================================================================
   11. Deliveries - thông tin giao của 1 đơn (1 đơn - tối đa 1 bản ghi)
   ===================================================================== */
CREATE TABLE Deliveries (
    DeliveryId   BIGINT IDENTITY(1,1) PRIMARY KEY,
    OrderId      BIGINT        NOT NULL,
    PartnerId    INT           NOT NULL,
    TrackingCode VARCHAR(50)   NULL,
    ShippingFee  DECIMAL(12,2) NOT NULL CONSTRAINT DF_Deliveries_Fee DEFAULT 0,
    Status       VARCHAR(20)   NOT NULL CONSTRAINT DF_Deliveries_Status DEFAULT 'DELIVERING',
    HandedOverAt DATETIME2     NOT NULL CONSTRAINT DF_Deliveries_HandedOverAt DEFAULT SYSDATETIME(),
    CompletedAt  DATETIME2     NULL,
    Note         NVARCHAR(500) NULL,
    CONSTRAINT UQ_Deliveries_OrderId UNIQUE (OrderId),
    CONSTRAINT FK_Deliveries_Orders
        FOREIGN KEY (OrderId) REFERENCES Orders(OrderId),
    CONSTRAINT FK_Deliveries_Partners
        FOREIGN KEY (PartnerId) REFERENCES DeliveryPartners(PartnerId),
    CONSTRAINT CK_Deliveries_Fee CHECK (ShippingFee >= 0),
    CONSTRAINT CK_Deliveries_Status CHECK (Status IN ('DELIVERING','DELIVERED','FAILED'))
);
GO

/* =====================================================================
   12. InventoryTransactions - phiếu nhập / xuất / điều chỉnh kho (mục 10.1)
       Quantity mang dấu: + nhập, - xuất; điều chỉnh (kiểm kê) có thể + hoặc -.
       StockAfter: tồn sau giao dịch (để đối chiếu, truy vết).
       EXPORT gắn với OrderId: ghi khi đơn chuyển sang PREPARING.
   ===================================================================== */
CREATE TABLE InventoryTransactions (
    TransactionId   BIGINT IDENTITY(1,1) PRIMARY KEY,
    IngredientId    INT           NOT NULL,
    TransactionType VARCHAR(20)   NOT NULL,
    Quantity        DECIMAL(12,2) NOT NULL,
    StockAfter      DECIMAL(12,2) NOT NULL,
    UnitCost        DECIMAL(12,2) NULL,                -- giá nhập / 1 đơn vị (phiếu nhập)
    SupplierId      INT           NULL,
    OrderId         BIGINT        NULL,
    Reason          NVARCHAR(500) NULL,
    CreatedBy       NVARCHAR(100) NOT NULL,
    CreatedAt       DATETIME2     NOT NULL CONSTRAINT DF_InvTx_CreatedAt DEFAULT SYSDATETIME(),
    CONSTRAINT FK_InvTx_Ingredients
        FOREIGN KEY (IngredientId) REFERENCES Ingredients(IngredientId),
    CONSTRAINT FK_InvTx_Suppliers
        FOREIGN KEY (SupplierId) REFERENCES Suppliers(SupplierId),
    CONSTRAINT FK_InvTx_Orders
        FOREIGN KEY (OrderId) REFERENCES Orders(OrderId),
    CONSTRAINT CK_InvTx_Type CHECK (TransactionType IN ('IMPORT','EXPORT','ADJUST')),
    CONSTRAINT CK_InvTx_Quantity CHECK (
        (TransactionType = 'IMPORT' AND Quantity > 0) OR
        (TransactionType = 'EXPORT' AND Quantity < 0) OR
        (TransactionType = 'ADJUST' AND Quantity <> 0)),
    CONSTRAINT CK_InvTx_StockAfter CHECK (StockAfter >= 0),
    CONSTRAINT CK_InvTx_UnitCost CHECK (UnitCost IS NULL OR UnitCost >= 0)
);
GO
CREATE INDEX IX_InvTx_Ingredient_CreatedAt ON InventoryTransactions(IngredientId, CreatedAt DESC);
-- Chống trừ kho 2 lần: mỗi đơn chỉ có tối đa 1 dòng xuất kho cho mỗi nguyên liệu
CREATE UNIQUE INDEX UX_InvTx_Order_Export ON InventoryTransactions(OrderId, IngredientId)
    WHERE TransactionType = 'EXPORT' AND OrderId IS NOT NULL;
GO

PRINT N'Đã tạo xong 15 bảng của database PHUCLONG.';
GO
