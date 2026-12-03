package com.phuclong.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Đưa thông tin dùng chung vào mọi trang Thymeleaf:
 * tên cửa hàng, người đang đăng nhập và quyền của họ (để ẩn/hiện menu).
 */
@ControllerAdvice(annotations = Controller.class)
public class GlobalModelAttributes {

    private final AppProperties appProperties;

    public GlobalModelAttributes(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @ModelAttribute("storeName")
    public String storeName() {
        return appProperties.storeName();
    }

    @ModelAttribute("storeTagline")
    public String storeTagline() {
        return appProperties.storeTagline();
    }

    /** Người đang đăng nhập (null nếu khách vãng lai). */
    @ModelAttribute("currentUser")
    public AppUserPrincipal currentUser() {
        return currentPrincipal();
    }

    /** Lấy principal hiện tại một cách an toàn. */
    public static AppUserPrincipal currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserPrincipal p) {
            return p;
        }
        return null;
    }
}
