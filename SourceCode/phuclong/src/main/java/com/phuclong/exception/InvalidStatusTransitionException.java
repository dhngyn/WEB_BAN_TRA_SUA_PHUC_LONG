package com.phuclong.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Chuyển trạng thái đơn không đúng quy trình (ví dụ PENDING -> COMPLETED)
 * hoặc đơn đã đổi trạng thái trước đó (bấm 2 lần) => HTTP 409 Conflict.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
