package com.todoapp.backend.auth;

import com.todoapp.backend.user.User;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

/** lib/auth-token.ts 와 같은 세션 토큰·쿠키 */
@Service
@RequiredArgsConstructor
public class SessionTokenService {

    public static final String SESSION_COOKIE = "session";
    public static final Duration MAX_AGE = Duration.ofDays(7);

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final AuthProperties props;

    public String issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId())
                .claim("email", user.getEmail())
                .issuedAt(now)
                .expiresAt(now.plus(MAX_AGE))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /** 서명·만료·필수 claim 이 모두 맞을 때만 사용자 반환 */
    public Optional<SessionUser> verify(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            SessionUser user = SessionUser.from(decoder.decode(token));
            return user.id() == null || user.email() == null ? Optional.empty() : Optional.of(user);
        } catch (JwtException e) {
            return Optional.empty();
        }
    }

    public ResponseCookie sessionCookie(String token) {
        return cookie(token, MAX_AGE);
    }

    public ResponseCookie clearedCookie() {
        return cookie("", Duration.ZERO);
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(SESSION_COOKIE, value)
                .httpOnly(true)
                .secure(props.cookieSecure())
                .sameSite("Lax")
                .maxAge(maxAge)
                .path("/")
                .build();
    }
}
