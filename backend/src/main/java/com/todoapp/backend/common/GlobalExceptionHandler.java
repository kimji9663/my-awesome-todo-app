package com.todoapp.backend.common;

import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.ErrorResponse;

/** 기존 Next.js API 와 같은 { "error": "메시지" } 형식으로 응답 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 기존 코드처럼 email → password (할일은 text → category) 순서로 첫 메시지 하나만 반환 */
    private static final List<String> FIELD_PRIORITY = List.of("email", "password", "text", "category");

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> handleApi(ApiException e) {
        return error(e.getStatus(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException e) {
        List<FieldError> errors = e.getBindingResult().getFieldErrors();
        String message = FIELD_PRIORITY.stream()
                .flatMap(field -> errors.stream().filter(err -> err.getField().equals(field)))
                .map(FieldError::getDefaultMessage)
                .findFirst()
                .orElseGet(() -> errors.isEmpty() ? "입력값을 확인해 주세요." : errors.get(0).getDefaultMessage());
        return error(HttpStatus.BAD_REQUEST, message);
    }

    /** JSON 이 아니거나 깨졌거나, 타입이 틀린 본문 (예: "text": 123) */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadable(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, ErrorMessages.BAD_REQUEST);
    }

    /**
     * 그 밖의 모든 예외.
     * Spring MVC 가 던지는 404(없는 경로)·405(메서드)·415(Content-Type) 등은 상태 코드를 유지하고
     * 메시지만 바꿈. 415 는 기존 앱처럼 400 "잘못된 요청입니다." 로 응답.
     * 예상하지 못한 예외는 500 으로 응답하고 원인은 로그에만 남김.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleOther(Exception e) {
        if (e instanceof ErrorResponse er) {
            HttpStatus status = HttpStatus.resolve(er.getStatusCode().value());
            if (status == null || status == HttpStatus.UNSUPPORTED_MEDIA_TYPE) {
                status = HttpStatus.BAD_REQUEST;
            }
            if (status.is4xxClientError()) {
                return ResponseEntity.status(status)
                        .headers(er.getHeaders()) // 405 의 Allow 헤더 등
                        .body(Map.of("error", ErrorMessages.forStatus(status)));
            }
        }
        log.error("Unhandled exception", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorMessages.SERVER_ERROR);
    }

    public static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
