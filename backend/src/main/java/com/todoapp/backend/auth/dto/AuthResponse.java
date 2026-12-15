package com.todoapp.backend.auth.dto;

/** 기존 응답과 같은 모양: { "ok": true, "user": { "id", "email" } } */
public record AuthResponse(boolean ok, UserResponse user) {
    public static AuthResponse of(UserResponse user) {
        return new AuthResponse(true, user);
    }
}
