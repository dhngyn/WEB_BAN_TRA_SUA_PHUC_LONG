-- Dữ liệu tối thiểu cho test (mật khẩu: Admin@123 / Staff@123 / User@123)
INSERT INTO Users (Username, PasswordHash, FullName, Phone, Role, IsActive) VALUES
 ('admin', '$2a$10$6NtTIDgP3ZjtmOitJGSNn.RqL7ZiJRfETPyXdxrbDv2vkJW3kwG4a', 'Quản lý', '0901000001', 'MANAGER', TRUE),
 ('staff', '$2a$10$gTTS7sevstd8BV4pwbs31.JeDFJElgXoBDMm8jTzEZ8URhwvdihGG', 'Nhân viên', '0901000002', 'STAFF', TRUE),
 ('user',  '$2a$10$A02j4tffQkfNZEta6KjrnuME.t/ZbiHcdmmcjJZlAadgOZzO71e02', 'Khách', '0900000000', 'CUSTOMER', TRUE);
INSERT INTO Categories (CategoryName, Description, IsActive) VALUES
 ('Trà sữa', 'Các loại trà sữa', TRUE),
 ('Trà trái cây', 'Trà trái cây', TRUE),
 ('Danh mục ẩn', 'Dùng để test', FALSE);
INSERT INTO Products (CategoryId, ProductName, Description, Price, ImageUrl, IsAvailable) VALUES
 (1, 'Trà sữa truyền thống', 'Demo', 45000, NULL, TRUE),     -- 1
 (1, 'Trà sữa matcha', 'Demo', 52000, NULL, TRUE),           -- 2
 (2, 'Trà đào', 'Demo', 42000, NULL, TRUE),                  -- 3
 (2, 'Món ngừng bán', 'Demo', 40000, NULL, FALSE),           -- 4
 (3, 'Món thuộc danh mục ẩn', 'Demo', 40000, NULL, TRUE),   -- 5
 (1, 'Trà sữa nguyên liệu hiếm', 'Demo', 50000, NULL, TRUE); -- 6 (nguyên liệu chỉ đủ 1 ly)
INSERT INTO Sizes (SizeName, ExtraPrice, SortOrder, IsActive) VALUES ('M', 0, 1, TRUE), ('L', 10000, 2, TRUE);
INSERT INTO Toppings (ToppingName, Price, IsAvailable) VALUES
 ('Trân châu đen', 8000, TRUE), ('Trân châu trắng', 10000, TRUE), ('Pudding', 10000, TRUE),
 ('Kem cheese', 12000, TRUE), ('Topping tạm hết', 9000, FALSE);
INSERT INTO DeliveryPartners (PartnerName, PartnerType, IsActive) VALUES ('Nhân viên giao', 'INTERNAL', TRUE);
-- Kho nguyên liệu (test tồn kho / công thức)
INSERT INTO Suppliers (SupplierName, Phone, IsActive) VALUES ('NCC test', '0281000001', TRUE);
INSERT INTO Ingredients (IngredientName, Unit, StockQuantity, MinStock, SupplierId, IsActive) VALUES
 ('Hồng trà', 'g', 1000, 100, 1, TRUE),        -- 1
 ('Sữa tươi', 'ml', 5000, 500, 1, TRUE),       -- 2
 ('Trân châu đen', 'g', 500, 100, 1, TRUE),    -- 3
 ('Bột matcha', 'g', 1000, 100, 1, TRUE),      -- 4
 ('Nguyên liệu hiếm', 'g', 10, 20, 1, TRUE);   -- 5 (sắp hết)
UPDATE Toppings SET IngredientId = 3, IngredientQuantity = 50 WHERE ToppingId = 1;
-- Món 1: size M (1) và L (2); món 2: chỉ size M; món 3 (Trà đào) cố ý KHÔNG có công thức
INSERT INTO ProductRecipes (ProductId, SizeId, IngredientId, Quantity) VALUES
 (1, 1, 1, 8), (1, 1, 2, 50),
 (1, 2, 1, 10), (1, 2, 2, 70),
 (2, 1, 4, 15), (2, 1, 2, 50), (2, 2, 4, 20), (2, 2, 2, 70),
 (6, 1, 5, 8), (6, 2, 5, 10);
