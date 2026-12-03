/* =====================================================================
   00_create_database.sql
   Mục đích : Tạo database PHUCLONG (chạy 1 lần trên SQL Server).
   Chạy bằng: SSMS (mở file -> Execute) hoặc
              sqlcmd -S localhost -U sa -P <mat_khau> -C -i 00_create_database.sql
   ===================================================================== */
IF DB_ID(N'PHUCLONG') IS NULL
BEGIN
    CREATE DATABASE PHUCLONG;
END
GO

PRINT N'Database PHUCLONG đã sẵn sàng.';
GO
