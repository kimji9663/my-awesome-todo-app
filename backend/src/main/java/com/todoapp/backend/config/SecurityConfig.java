package com.todoapp.backend.config;

import static org.springframework.security.config.Customizer.withDefaults;

import com.todoapp.backend.auth.SessionTokenService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 인증: 로그인 시 발급한 JWT 를 "session" 쿠키(httpOnly, SameSite=Lax)에서 읽어 검증.
 *
 * <p>CSRF: 기존 Next.js 앱과 같이 CSRF 토큰 없이 SameSite=Lax 쿠키에 의존.
 * Lax 쿠키는 다른 사이트에서 보내는 POST/PATCH/DELETE 에 실리지 않고,
 * 모든 API 가 JSON 본문만 받으므로 일반 HTML 폼으로는 호출할 수 없음.
 */
@Configuration
public class SecurityConfig {

    private static final String UNAUTHORIZED_JSON = "{\"error\":\"인증이 필요합니다.\"}";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(sessionCookieResolver())
                        .authenticationEntryPoint(unauthorized())
                        .jwt(withDefaults()))
                .exceptionHandling(e -> e.authenticationEntryPoint(unauthorized()));
        return http.build();
    }

    /**
     * Authorization 헤더 대신 session 쿠키에서 토큰을 꺼냄.
     * /api/auth/** 는 쿠키가 만료·변조돼도 로그인·회원가입이 되도록 여기서 검사하지 않음
     * (me 는 컨트롤러에서 직접 검증해 user: null 로 응답).
     */
    private BearerTokenResolver sessionCookieResolver() {
        return (HttpServletRequest request) -> {
            if (request.getRequestURI().startsWith("/api/auth/") || request.getCookies() == null) {
                return null;
            }
            return Arrays.stream(request.getCookies())
                    .filter(c -> SessionTokenService.SESSION_COOKIE.equals(c.getName()))
                    .map(Cookie::getValue)
                    .filter(v -> !v.isBlank())
                    .findFirst()
                    .orElse(null);
        };
    }

    /** 토큰이 없거나 잘못됐을 때 기존 API 와 같은 401 응답 */
    private AuthenticationEntryPoint unauthorized() {
        return (req, res, ex) -> {
            res.setStatus(401);
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            res.setCharacterEncoding("UTF-8");
            res.getWriter().write(UNAUTHORIZED_JSON);
        };
    }

    /** 기존 앱(bcryptjs, cost 12)과 같은 강도. 기존 해시($2a$/$2b$)도 그대로 검증 가능 */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /** 아이디/비밀번호 기본 로그인은 쓰지 않음 — 시작 시 임시 비밀번호가 생성되지 않게 함 */
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UnsupportedOperationException();
        };
    }
}
