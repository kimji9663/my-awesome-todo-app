package com.todoapp.backend.auth;

import com.todoapp.backend.auth.dto.AuthResponse;
import com.todoapp.backend.auth.dto.LoginRequest;
import com.todoapp.backend.auth.dto.MeResponse;
import com.todoapp.backend.common.OkResponse;
import com.todoapp.backend.auth.dto.RegisterRequest;
import com.todoapp.backend.auth.dto.UserResponse;
import com.todoapp.backend.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 기존 app/api/auth/* 와 같은 요청·응답·쿠키 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SessionTokenService tokens;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        return signedIn(authService.register(req));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return signedIn(authService.login(req));
    }

    @PostMapping("/logout")
    public ResponseEntity<OkResponse> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokens.clearedCookie().toString())
                .body(OkResponse.OK);
    }

    /** 기존처럼 DB 를 보지 않고 토큰 내용만으로 응답. 토큰이 없거나 잘못되면 user: null */
    @GetMapping("/me")
    public MeResponse me(
            @CookieValue(name = SessionTokenService.SESSION_COOKIE, required = false) String token) {
        return new MeResponse(tokens.verify(token)
                .map(u -> new UserResponse(u.id(), u.email()))
                .orElse(null));
    }

    private ResponseEntity<AuthResponse> signedIn(User user) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokens.sessionCookie(tokens.issue(user)).toString())
                .body(AuthResponse.of(UserResponse.from(user)));
    }
}
