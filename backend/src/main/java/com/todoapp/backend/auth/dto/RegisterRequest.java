package com.todoapp.backend.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 기존 zod 스키마: email 형식, password 8자 이상 */
public record RegisterRequest(
        @NotNull(message = AuthMessages.INVALID_EMAIL)
        @Email(regexp = AuthMessages.EMAIL_REGEX, message = AuthMessages.INVALID_EMAIL)
        String email,

        @NotNull(message = "비밀번호는 8자 이상이어야 합니다.")
        @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.")
        String password) {}
