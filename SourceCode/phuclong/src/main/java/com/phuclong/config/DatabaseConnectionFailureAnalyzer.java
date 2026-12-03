package com.phuclong.config;

import java.util.Locale;
import org.springframework.boot.diagnostics.AbstractFailureAnalyzer;
import org.springframework.boot.diagnostics.FailureAnalysis;

/**
 * TC12 - Khi không kết nối được SQL Server lúc khởi động, in ra thông báo tiếng Việt rõ ràng
 * kèm cách khắc phục, thay vì chỉ có stack trace dài.
 * Đăng ký trong META-INF/spring.factories.
 */
public class DatabaseConnectionFailureAnalyzer extends AbstractFailureAnalyzer<Throwable> {

    @Override
    protected FailureAnalysis analyze(Throwable rootFailure, Throwable cause) {
        Throwable t = rootFailure;
        while (t != null) {
            String cls = t.getClass().getName();
            String msg = t.getMessage() == null ? "" : t.getMessage();
            String lower = msg.toLowerCase(Locale.ROOT);
            if (cls.contains("SQLServerException") || lower.contains("tcp/ip connection")
                    || lower.contains("login failed for user") || lower.contains("cannot open database")
                    || lower.contains("unable to determine dialect without jdbc metadata")
                    || lower.contains("unable to open jdbc connection")) {
                return new FailureAnalysis(
                        "KHÔNG KẾT NỐI ĐƯỢC SQL SERVER (database PHUCLONG).\nChi tiết: " + msg,
                        buildAction(lower), t);
            }
            if (cls.contains("SchemaManagementException")) {
                return new FailureAnalysis(
                        "CẤU TRÚC BẢNG TRONG DATABASE KHÔNG KHỚP VỚI ENTITY.\nChi tiết: " + msg,
                        "Chạy lại Database/01_create_schema.sql rồi 02_seed_data.sql trên database PHUCLONG, "
                                + "sau đó khởi động lại ứng dụng.", t);
            }
            t = t.getCause();
        }
        return null;
    }

    private static String buildAction(String lowerMsg) {
        if (lowerMsg.contains("login failed")) {
            return "Sai tài khoản/mật khẩu SQL Server. Kiểm tra DB_USERNAME, DB_PASSWORD hoặc file "
                    + "src/main/resources/application-local.properties. Đảm bảo SQL Server bật chế độ "
                    + "'SQL Server and Windows Authentication mode' và tài khoản sa đã Enable.";
        }
        if (lowerMsg.contains("cannot open database")) {
            return "Chưa có database PHUCLONG. Chạy lần lượt Database/00_create_database.sql, "
                    + "01_create_schema.sql, 02_seed_data.sql trong SSMS.";
        }
        return "1) Mở SQL Server Configuration Manager, bảo đảm dịch vụ SQL Server đang chạy.\n"
                + "2) Bật TCP/IP (SQL Server Network Configuration > Protocols) và cổng 1433, rồi restart dịch vụ.\n"
                + "3) Kiểm tra URL trong application.properties: jdbc:sqlserver://localhost:1433;databaseName=PHUCLONG.\n"
                + "4) Nếu dùng instance tên SQLEXPRESS: đặt biến DB_URL=jdbc:sqlserver://localhost\\SQLEXPRESS;"
                + "databaseName=PHUCLONG;encrypt=true;trustServerCertificate=true";
    }
}
