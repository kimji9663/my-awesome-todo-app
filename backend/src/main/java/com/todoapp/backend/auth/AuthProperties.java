package com.todoapp.backend.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.yml 의 app.auth.* */
@ConfigurationProperties("app.auth")
public record AuthProperties(String secret, boolean cookieSecure) {

    public AuthProperties {
        // 기존 lib/auth-token.ts 와 같은 규칙
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("AUTH_SECRET must be set and at least 32 characters");
        }
    }
}
