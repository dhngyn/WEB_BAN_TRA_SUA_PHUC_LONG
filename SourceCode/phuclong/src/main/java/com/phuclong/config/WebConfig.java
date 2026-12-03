package com.phuclong.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Cấu hình web chung (Người 1). */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AppProperties appProperties;

    public WebConfig(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    /**
     * Đồng hồ hệ thống theo múi giờ cửa hàng. Mọi thời điểm (OrderDate, UpdatedAt...)
     * đều lấy từ Clock này để báo cáo theo ngày luôn đúng giờ Việt Nam.
     */
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of(appProperties.timeZone()));
    }

    /** Phục vụ ảnh sản phẩm đã tải lên: /uploads/** => thư mục app.upload-dir. */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(appProperties.uploadDir()).toAbsolutePath().normalize();
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
