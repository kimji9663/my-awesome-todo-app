package com.todoapp.backend.auth;

import com.todoapp.backend.auth.dto.LoginRequest;
import com.todoapp.backend.auth.dto.RegisterRequest;
import com.todoapp.backend.common.ApiException;
import com.todoapp.backend.user.User;
import com.todoapp.backend.user.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String EMAIL_TAKEN = "이미 사용 중인 이메일입니다.";
    private static final String BAD_CREDENTIALS = "이메일 또는 비밀번호가 올바르지 않습니다.";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User register(RegisterRequest req) {
        String email = normalize(req.email());
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, EMAIL_TAKEN);
        }
        try {
            return users.saveAndFlush(new User(email, passwordEncoder.encode(req.password())));
        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 이메일로 가입한 경우 (unique 제약)
            throw new ApiException(HttpStatus.CONFLICT, EMAIL_TAKEN);
        }
    }

    @Transactional(readOnly = true)
    public User login(LoginRequest req) {
        User user = users.findByEmail(normalize(req.email()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS));
        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_CREDENTIALS);
        }
        return user;
    }

    private static String normalize(String email) {
        return email.toLowerCase(Locale.ROOT).trim();
    }
}
