package com.todoapp.backend.auth.dto;

/** GET /api/auth/me — 로그인 안 됐으면 { "user": null } */
public record MeResponse(UserResponse user) {}
