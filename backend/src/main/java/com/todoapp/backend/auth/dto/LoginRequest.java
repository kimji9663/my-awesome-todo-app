package com.todoapp.backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** 기존 zod 스키마: email 형식, password 1자 이상 */
public record LoginRequest(
        @NotNull(message = AuthMessages.INVALID_EMAIL)
        @Email(regexp = AuthMessages.EMAIL_REGEX, message = AuthMessages.INVALID_EMAIL)
        String email,

        @NotEmpty(message = "비밀번호를 입력해 주세요.")
        String password) {}
