package com.phuclong.config;

import com.phuclong.entity.Role;
import com.phuclong.entity.User;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Thông tin người đăng nhập lưu trong phiên (Spring Security).
 * Quyền được cấp dạng ROLE_CUSTOMER / ROLE_STAFF / ROLE_MANAGER.
 */
public class AppUserPrincipal implements UserDetails {

    private final Integer userId;
    private final String username;
    private final String passwordHash;
    private final String fullName;
    private final String phone;
    private final String address;
    private final Role role;
    private final boolean active;

    public AppUserPrincipal(User user) {
        this.userId = user.getUserId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.fullName = user.getFullName();
        this.phone = user.getPhone();
        this.address = user.getAddress();
        this.role = user.getRole();
        this.active = Boolean.TRUE.equals(user.getIsActive());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }

    /** Nhân viên hoặc quản lý. */
    public boolean isStaff() {
        return role == Role.STAFF || role == Role.MANAGER;
    }

    public boolean isManager() {
        return role == Role.MANAGER;
    }

    public Integer getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public Role getRole() {
        return role;
    }
}
