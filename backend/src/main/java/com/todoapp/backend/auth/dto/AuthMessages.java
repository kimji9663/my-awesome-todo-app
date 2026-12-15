package com.todoapp.backend.auth.dto;

final class AuthMessages {
    static final String INVALID_EMAIL = "올바른 이메일을 입력해 주세요.";
    /** @Email 기본 규칙은 "a@b" 도 통과시켜서, zod 처럼 도메인에 점이 있어야 통과하도록 보강 */
    static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private AuthMessages() {}
}
