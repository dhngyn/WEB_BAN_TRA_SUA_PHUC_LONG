package com.phuclong.service;

import com.phuclong.dto.RegisterForm;
import com.phuclong.dto.StaffAccountForm;
import com.phuclong.entity.Role;
import com.phuclong.entity.User;
import com.phuclong.exception.BusinessException;
import com.phuclong.exception.ResourceNotFoundException;
import com.phuclong.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Nghiệp vụ tài khoản: đăng ký khách hàng, tạo/khóa tài khoản nhân viên. */
@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /** Khách tự đăng ký => luôn là CUSTOMER. */
    @Transactional
    public User registerCustomer(RegisterForm form) {
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new BusinessException("confirmPassword", "Mật khẩu nhập lại không khớp.");
        }
        String username = form.getUsername().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException("username", "Tên đăng nhập đã được sử dụng.");
        }
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        u.setFullName(form.getFullName().trim());
        u.setPhone(form.getPhone().trim());
        u.setEmail(blankToNull(form.getEmail()));
        u.setAddress(blankToNull(form.getAddress()));
        u.setRole(Role.CUSTOMER);
        u.setIsActive(true);
        u.setCreatedAt(LocalDateTime.now(clock));
        User saved = userRepository.save(u);
        log.info("Đăng ký tài khoản khách hàng mới: {}", username);
        return saved;
    }

    /** Quản lý tạo tài khoản STAFF hoặc MANAGER. */
    @Transactional
    public User createStaffAccount(StaffAccountForm form, String createdBy) {
        Role role;
        try {
            role = Role.valueOf(form.getRole());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new BusinessException("role", "Vai trò không hợp lệ.");
        }
        if (role == Role.CUSTOMER) {
            throw new BusinessException("role", "Chỉ tạo tài khoản nhân viên hoặc quản lý tại đây.");
        }
        String username = form.getUsername().trim();
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException("username", "Tên đăng nhập đã được sử dụng.");
        }
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        u.setFullName(form.getFullName().trim());
        u.setPhone(blankToNull(form.getPhone()));
        u.setRole(role);
        u.setIsActive(true);
        u.setCreatedAt(LocalDateTime.now(clock));
        User saved = userRepository.save(u);
        log.info("{} đã tạo tài khoản {} với vai trò {}", createdBy, username, role);
        return saved;
    }

    /** Khóa / mở khóa tài khoản; không cho tự khóa chính mình. */
    @Transactional
    public User toggleActive(Integer userId, String currentUsername) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản mã " + userId + "."));
        if (u.getUsername().equalsIgnoreCase(currentUsername)) {
            throw new BusinessException("Bạn không thể tự khóa tài khoản đang đăng nhập.");
        }
        u.setIsActive(!Boolean.TRUE.equals(u.getIsActive()));
        log.info("{} đã {} tài khoản {}", currentUsername, u.getIsActive() ? "mở khóa" : "khóa", u.getUsername());
        return u;
    }

    @Transactional(readOnly = true)
    public List<User> findAll() {
        return userRepository.findAllByOrderByRoleDescUserIdAsc();
    }

    @Transactional(readOnly = true)
    public User getById(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản mã " + userId + "."));
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
