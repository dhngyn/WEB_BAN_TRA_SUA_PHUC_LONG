package com.phuclong.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Định dạng lỗi thống nhất của mọi API.
 *
 * @param timestamp thời điểm xảy ra lỗi
 * @param status    mã HTTP (400, 404, 409...)
 * @param error     tên mã HTTP
 * @param message   thông báo tiếng Việt dễ hiểu để hiển thị cho người dùng
 * @param path      đường dẫn API bị lỗi
 * @param errors    lỗi theo từng trường (tên trường -> thông báo)
 */
public record ApiError(LocalDateTime timestamp, int status, String error, String message,
                       String path, Map<String, String> errors) {
}
