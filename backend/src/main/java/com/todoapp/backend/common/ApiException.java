package com.todoapp.backend.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** { "error": message } 형태로 응답할 예외 */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }
}
