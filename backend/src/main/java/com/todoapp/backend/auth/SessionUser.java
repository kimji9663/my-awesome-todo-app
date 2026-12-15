package com.todoapp.backend.auth;

import org.springframework.security.oauth2.jwt.Jwt;

/** 세션 토큰에 담긴 사용자 (sub = userId, email) */
public record SessionUser(String id, String email) {

    public static SessionUser from(Jwt jwt) {
        return new SessionUser(jwt.getSubject(), jwt.getClaimAsString("email"));
    }
}
