package com.phuclong.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Form đăng ký tài khoản khách hàng. */
public class RegisterForm {

    @NotBlank(message = "Vui lòng nhập tên đăng nhập.")
    @Pattern(regexp = "^[a-zA-Z0-9_.]{4,50}$",
            message = "Tên đăng nhập 4-50 ký tự, chỉ gồm chữ không dấu, số, dấu chấm hoặc gạch dưới.")
    private String username;

    @NotBlank(message = "Vui lòng nhập mật khẩu.")
    @Size(min = 6, max = 64, message = "Mật khẩu từ 6 đến 64 ký tự.")
    private String password;

    @NotBlank(message = "Vui lòng nhập lại mật khẩu.")
    private String confirmPassword;

    @NotBlank(message = "Vui lòng nhập họ tên.")
    @Size(max = 120, message = "Họ tên tối đa 120 ký tự.")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập số điện thoại.")
    @Pattern(regexp = "^0\\d{9,10}$", message = "Số điện thoại phải gồm 10-11 chữ số và bắt đầu bằng 0.")
    private String phone;

    @Email(message = "Email không hợp lệ.")
    @Size(max = 120, message = "Email tối đa 120 ký tự.")
    private String email;

    @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự.")
    private String address;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
