-- Schema tương đương Database/01_create_schema.sql, viết lại cho H2 (chỉ dùng khi chạy test)
DROP ALL OBJECTS;

CREATE TABLE Users (
    UserId INT IDENTITY PRIMARY KEY,
    Username VARCHAR(50) NOT NULL UNIQUE,
    PasswordHash VARCHAR(100) NOT NULL,
    FullName VARCHAR(120) NOT NULL,
    Phone VARCHAR(20), Email VARCHAR(120), Address VARCHAR(500),
    Role VARCHAR(20) DEFAULT 'CUSTOMER' NOT NULL CHECK (Role IN ('CUSTOMER','STAFF','MANAGER')),
    IsActive BOOLEAN DEFAULT TRUE NOT NULL,
    CreatedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
CREATE TABLE Categories (
    CategoryId INT IDENTITY PRIMARY KEY,
    CategoryName VARCHAR(100) NOT NULL,
    Description VARCHAR(500),
    IsActive BOOLEAN DEFAULT TRUE NOT NULL
);
CREATE TABLE Products (
    ProductId INT IDENTITY PRIMARY KEY,
    CategoryId INT NOT NULL REFERENCES Categories(CategoryId),
    ProductName VARCHAR(150) NOT NULL,
    Description VARCHAR(1000),
    Price DECIMAL(12,2) NOT NULL CHECK (Price >= 0),
    ImageUrl VARCHAR(500),
    IsAvailable BOOLEAN DEFAULT TRUE NOT NULL
);
CREATE TABLE Sizes (
    SizeId INT IDENTITY PRIMARY KEY,
    SizeName VARCHAR(20) NOT NULL UNIQUE,
    ExtraPrice DECIMAL(12,2) DEFAULT 0 NOT NULL,
    SortOrder INT DEFAULT 0 NOT NULL,
    IsActive BOOLEAN DEFAULT TRUE NOT NULL
);
CREATE TABLE Suppliers (
    SupplierId INT IDENTITY PRIMARY KEY,
    SupplierName VARCHAR(150) NOT NULL,
    Phone VARCHAR(20), Address VARCHAR(500),
    IsActive BOOLEAN DEFAULT TRUE NOT NULL
);
CREATE TABLE Ingredients (
    IngredientId INT IDENTITY PRIMARY KEY,
    IngredientName VARCHAR(100) NOT NULL UNIQUE,
    Unit VARCHAR(20) NOT NULL,
    StockQuantity DECIMAL(12,2) DEFAULT 0 NOT NULL CHECK (StockQuantity >= 0),
    MinStock DECIMAL(12,2) DEFAULT 0 NOT NULL CHECK (MinStock >= 0),
    SupplierId INT REFERENCES Suppliers(SupplierId),
    IsActive BOOLEAN DEFAULT TRUE NOT NULL,
    UpdatedAt TIMESTAMP
);
CREATE TABLE Toppings (
    ToppingId INT IDENTITY PRIMARY KEY,
    ToppingName VARCHAR(100) NOT NULL,
    Price DECIMAL(12,2) NOT NULL,
    IsAvailable BOOLEAN DEFAULT TRUE NOT NULL,
    IngredientId INT REFERENCES Ingredients(IngredientId),
    IngredientQuantity DECIMAL(10,2)
);
CREATE TABLE ProductRecipes (
    RecipeId INT IDENTITY PRIMARY KEY,
    ProductId INT NOT NULL REFERENCES Products(ProductId),
    SizeId INT NOT NULL REFERENCES Sizes(SizeId),
    IngredientId INT NOT NULL REFERENCES Ingredients(IngredientId),
    Quantity DECIMAL(10,2) NOT NULL CHECK (Quantity > 0),
    UNIQUE (ProductId, SizeId, IngredientId)
);
CREATE TABLE Orders (
    OrderId BIGINT IDENTITY PRIMARY KEY,
    UserId INT REFERENCES Users(UserId),
    CustomerName VARCHAR(120) NOT NULL,
    Phone VARCHAR(20) NOT NULL,
    DeliveryAddress VARCHAR(500) NOT NULL,
    DeliveryMethod VARCHAR(20) DEFAULT 'DELIVERY' NOT NULL,
    OrderDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    Status VARCHAR(30) DEFAULT 'PENDING' NOT NULL
        CHECK (Status IN ('PENDING','CONFIRMED','PREPARING','READY','DELIVERING','COMPLETED','CANCELLED')),
    TotalAmount DECIMAL(12,2) NOT NULL CHECK (TotalAmount >= 0),
    Note VARCHAR(500), CancelReason VARCHAR(500), UpdatedAt TIMESTAMP
);
CREATE TABLE OrderDetails (
    OrderDetailId BIGINT IDENTITY PRIMARY KEY,
    OrderId BIGINT NOT NULL REFERENCES Orders(OrderId),
    ProductId INT NOT NULL REFERENCES Products(ProductId),
    Quantity INT NOT NULL CHECK (Quantity > 0),
    BasePrice DECIMAL(12,2) DEFAULT 0 NOT NULL,
    SizeId INT REFERENCES Sizes(SizeId),
    SizeName VARCHAR(20),
    SizeExtraPrice DECIMAL(12,2) DEFAULT 0 NOT NULL,
    IceLevel VARCHAR(20),
    SugarLevel INT,
    ToppingPrice DECIMAL(12,2) DEFAULT 0 NOT NULL,
    UnitPrice DECIMAL(12,2) NOT NULL CHECK (UnitPrice >= 0),
    LineTotal DECIMAL(23,2) GENERATED ALWAYS AS (Quantity * UnitPrice)
);
CREATE TABLE OrderDetailToppings (
    OrderDetailToppingId BIGINT IDENTITY PRIMARY KEY,
    OrderDetailId BIGINT NOT NULL REFERENCES OrderDetails(OrderDetailId),
    ToppingId INT NOT NULL REFERENCES Toppings(ToppingId),
    ToppingName VARCHAR(100) NOT NULL,
    Price DECIMAL(12,2) NOT NULL
);
CREATE TABLE OrderStatusHistory (
    HistoryId BIGINT IDENTITY PRIMARY KEY,
    OrderId BIGINT NOT NULL REFERENCES Orders(OrderId),
    FromStatus VARCHAR(30), ToStatus VARCHAR(30) NOT NULL,
    ChangedBy VARCHAR(100) NOT NULL,
    ChangedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    Note VARCHAR(500)
);
CREATE TABLE DeliveryPartners (
    PartnerId INT IDENTITY PRIMARY KEY,
    PartnerName VARCHAR(100) NOT NULL,
    PartnerType VARCHAR(20) DEFAULT 'INTERNAL' NOT NULL,
    ContactPhone VARCHAR(20),
    IsActive BOOLEAN DEFAULT TRUE NOT NULL
);
CREATE TABLE Deliveries (
    DeliveryId BIGINT IDENTITY PRIMARY KEY,
    OrderId BIGINT NOT NULL UNIQUE REFERENCES Orders(OrderId),
    PartnerId INT NOT NULL REFERENCES DeliveryPartners(PartnerId),
    TrackingCode VARCHAR(50),
    ShippingFee DECIMAL(12,2) DEFAULT 0 NOT NULL,
    Status VARCHAR(20) DEFAULT 'DELIVERING' NOT NULL,
    HandedOverAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    CompletedAt TIMESTAMP, Note VARCHAR(500)
);
CREATE TABLE InventoryTransactions (
    TransactionId BIGINT IDENTITY PRIMARY KEY,
    IngredientId INT NOT NULL REFERENCES Ingredients(IngredientId),
    TransactionType VARCHAR(20) NOT NULL CHECK (TransactionType IN ('IMPORT','EXPORT','ADJUST')),
    Quantity DECIMAL(12,2) NOT NULL,
    StockAfter DECIMAL(12,2) NOT NULL CHECK (StockAfter >= 0),
    UnitCost DECIMAL(12,2),
    SupplierId INT REFERENCES Suppliers(SupplierId),
    OrderId BIGINT REFERENCES Orders(OrderId),
    Reason VARCHAR(500),
    CreatedBy VARCHAR(100) NOT NULL,
    CreatedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
