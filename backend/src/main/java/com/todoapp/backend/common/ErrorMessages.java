package com.todoapp.backend.common;

import org.springframework.http.HttpStatus;

/** 상태 코드별 기본 메시지 (기존 Next.js 앱의 메시지와 같은 말투) */
public final class ErrorMessages {

    public static final String BAD_REQUEST = "잘못된 요청입니다.";
    public static final String UNAUTHORIZED = "인증이 필요합니다.";
    public static final String NOT_FOUND = "요청한 경로를 찾을 수 없습니다.";
    public static final String METHOD_NOT_ALLOWED = "지원하지 않는 요청 방식입니다.";
    public static final String SERVER_ERROR = "서버 오류가 발생했습니다.";

    private ErrorMessages() {}

    public static String forStatus(HttpStatus status) {
        return switch (status) {
            case BAD_REQUEST, UNSUPPORTED_MEDIA_TYPE -> BAD_REQUEST;
            case UNAUTHORIZED, FORBIDDEN -> UNAUTHORIZED;
            case NOT_FOUND -> NOT_FOUND;
            case METHOD_NOT_ALLOWED -> METHOD_NOT_ALLOWED;
            default -> status.is4xxClientError() ? BAD_REQUEST : SERVER_ERROR;
        };
    }
}
