/* =====================================================================
   03_check_queries.sql  (Phụ lục B - kiểm tra dữ liệu sau khi cài)
   ===================================================================== */
USE PHUCLONG;
GO

-- 1. Danh sách bảng
SELECT TABLE_NAME
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

-- 2. Dữ liệu chính
SELECT * FROM Categories;
SELECT * FROM Products;
SELECT * FROM Orders ORDER BY OrderDate DESC;
SELECT * FROM OrderDetails;

-- 3. Kiểm tra TotalAmount = tổng LineTotal (kết quả đúng: 0 dòng)
SELECT o.OrderId, o.TotalAmount, SUM(d.LineTotal) AS SumLineTotal
FROM Orders o JOIN OrderDetails d ON d.OrderId = o.OrderId
GROUP BY o.OrderId, o.TotalAmount
HAVING o.TotalAmount <> SUM(d.LineTotal);

-- 4. Kiểm tra đơn không có chi tiết (kết quả đúng: 0 dòng)
SELECT o.OrderId FROM Orders o
WHERE NOT EXISTS (SELECT 1 FROM OrderDetails d WHERE d.OrderId = o.OrderId);

-- 5. Doanh thu theo ngày (chỉ tính đơn COMPLETED)
SELECT CAST(OrderDate AS DATE) AS Ngay,
       COUNT(*)                AS SoDonHoanTat,
       SUM(TotalAmount)        AS DoanhThu
FROM Orders
WHERE Status = 'COMPLETED'
GROUP BY CAST(OrderDate AS DATE)
ORDER BY Ngay DESC;

-- 6. Thử ràng buộc CHECK (phải BÁO LỖI, không thêm được):
-- INSERT INTO Products (CategoryId, ProductName, Price) VALUES (1, N'Giá âm', -1000);
-- INSERT INTO Orders (CustomerName, Phone, DeliveryAddress, Status, TotalAmount)
--        VALUES (N'Test', '0900', N'HCM', 'UNKNOWN', 0);

-- 7. Tồn kho: nguyên liệu sắp hết / hết hàng
SELECT IngredientName, StockQuantity, MinStock, Unit,
       CASE WHEN StockQuantity = 0 THEN N'Hết hàng'
            WHEN StockQuantity <= MinStock THEN N'Sắp hết' ELSE N'Đủ dùng' END AS TrangThai
FROM Ingredients
WHERE IsActive = 1
ORDER BY StockQuantity * 1.0 / NULLIF(MinStock, 0);

-- 8. Công thức của 1 món (ví dụ món 1) theo size
SELECT p.ProductName, s.SizeName, i.IngredientName, r.Quantity, i.Unit
FROM ProductRecipes r
JOIN Products p ON p.ProductId = r.ProductId
JOIN Sizes s ON s.SizeId = r.SizeId
JOIN Ingredients i ON i.IngredientId = r.IngredientId
WHERE r.ProductId = 1
ORDER BY s.SortOrder, i.IngredientName;

-- 9. Lịch sử phiếu kho mới nhất
SELECT TOP 30 t.CreatedAt, t.TransactionType, i.IngredientName, t.Quantity, t.StockAfter, t.OrderId, t.Reason, t.CreatedBy
FROM InventoryTransactions t JOIN Ingredients i ON i.IngredientId = t.IngredientId
ORDER BY t.CreatedAt DESC, t.TransactionId DESC;

-- 10. Đối chiếu: tồn hiện tại phải bằng tổng các phiếu kho (kết quả rỗng = khớp)
SELECT i.IngredientName, i.StockQuantity, SUM(t.Quantity) AS TongPhieu
FROM Ingredients i LEFT JOIN InventoryTransactions t ON t.IngredientId = i.IngredientId
GROUP BY i.IngredientId, i.IngredientName, i.StockQuantity
HAVING i.StockQuantity <> ISNULL(SUM(t.Quantity), 0);
GO
