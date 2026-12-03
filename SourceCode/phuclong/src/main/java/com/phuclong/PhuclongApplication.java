package com.phuclong;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Điểm khởi động ứng dụng Spring Boot.
 * Chạy: ./mvnw spring-boot:run  (Windows: mvnw.cmd spring-boot:run)
 * Sau đó mở http://localhost:8080
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PhuclongApplication {

    public static void main(String[] args) {
        SpringApplication.run(PhuclongApplication.class, args);
    }
}
