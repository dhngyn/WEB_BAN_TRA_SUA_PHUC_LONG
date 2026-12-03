package com.phuclong.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;

/**
 * Cấu hình bảo mật (Người 1 + mục 10.4 tài liệu).
 *
 * Phân quyền:
 * - Khách (không cần đăng nhập): xem menu, giỏ hàng, đặt đơn, tra cứu đơn bằng mã + SĐT.
 * - CUSTOMER: thêm trang "Đơn của tôi".
 * - STAFF, MANAGER: khu vực nhân viên /staff/** và API /api/staff/**.
 * - MANAGER: báo cáo doanh thu, quản trị menu/tài khoản /admin/**.
 *
 * CSRF được BẬT (không tắt như khuyến cáo). JavaScript gửi token qua header X-CSRF-TOKEN
 * lấy từ thẻ meta trong layout.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final LoginSuccessHandler loginSuccessHandler;

    public SecurityConfig(LoginSuccessHandler loginSuccessHandler) {
        this.loginSuccessHandler = loginSuccessHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // ---- Tài nguyên tĩnh & trang công khai ----
                .requestMatchers("/css/**", "/js/**", "/images/**", "/uploads/**", "/favicon.ico", "/error").permitAll()
                .requestMatchers("/", "/login", "/register", "/access-denied").permitAll()
                .requestMatchers("/customer/account/**").hasRole("CUSTOMER")
                .requestMatchers("/customer/**").permitAll()
                // ---- API công khai cho khách ----
                .requestMatchers(HttpMethod.GET, "/api/categories", "/api/products", "/api/products/*", "/api/options").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/orders", "/api/orders/preview", "/api/orders/*/cancel").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/orders/*").permitAll()
                // ---- API cho khách đã đăng nhập ----
                .requestMatchers("/api/me/**").hasRole("CUSTOMER")
                // ---- Báo cáo: chỉ quản lý ----
                .requestMatchers("/staff/reports", "/api/staff/reports/**").hasRole("MANAGER")
                // ---- Khu vực nhân viên ----
                .requestMatchers("/staff/**", "/api/staff/**").hasAnyRole("STAFF", "MANAGER")
                // ---- Quản trị ----
                .requestMatchers("/admin/**").hasRole("MANAGER")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .successHandler(loginSuccessHandler)
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/?logout")
                .deleteCookies("JSESSIONID")
                .permitAll())
            .exceptionHandling(ex -> ex
                // API trả JSON 401/403 thay vì chuyển hướng sang trang đăng nhập
                .defaultAuthenticationEntryPointFor(
                    (req, res, e) -> writeJson(res, 401, "Vui lòng đăng nhập để tiếp tục.", req),
                    apiMatcher())
                // Dùng chung cho cả thiếu quyền và sai/thiếu CSRF token:
                // API => JSON 403; trang HTML => chuyển sang /access-denied
                .accessDeniedHandler((req, res, e) -> {
                    if (apiMatcher().matches(req)) {
                        writeJson(res, 403, "Bạn không có quyền thực hiện thao tác này "
                                + "hoặc phiên làm việc đã hết hạn (vui lòng tải lại trang).", req);
                    } else {
                        res.sendRedirect(req.getContextPath() + "/access-denied");
                    }
                }));
        return http.build();
    }

    /** Khớp mọi đường dẫn bắt đầu bằng /api/. */
    private static RequestMatcher apiMatcher() {
        return request -> request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    /** Ghi lỗi JSON cùng định dạng với ApiError. */
    private static void writeJson(HttpServletResponse res, int status, String message, HttpServletRequest req)
            throws IOException {
        res.setStatus(status);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.setContentType("application/json;charset=UTF-8");
        String error = status == 401 ? "Unauthorized" : "Forbidden";
        String json = "{\"status\":" + status + ",\"error\":\"" + error + "\",\"message\":\"" + message
                + "\",\"path\":\"" + req.getRequestURI().replace("\"", "") + "\",\"errors\":{}}";
        res.getWriter().write(json);
    }
}
