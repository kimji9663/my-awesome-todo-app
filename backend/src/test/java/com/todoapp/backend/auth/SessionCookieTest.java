package com.todoapp.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** 로컬 PostgreSQL 에서 실행. @Transactional 로 테스트마다 롤백. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SessionCookieTest {

    /** 인증만 통과하면 되는 경로. 없는 id 라 인증되면 404, 아니면 401 */
    private static final String PROTECTED = "/api/todos/no-such-id";

    @Autowired MockMvc mvc;
    @Autowired JwtEncoder encoder;

    private String registerAndGetCookieHeader(String email) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);
    }

    private static String tokenOf(String setCookie) {
        return setCookie.substring("session=".length(), setCookie.indexOf(';'));
    }

    private String sign(JwtEncoder enc, String sub, String email, Instant exp) {
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(sub).claim("email", email)
                .issuedAt(exp.minusSeconds(60)).expiresAt(exp).build();
        return enc.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Test
    void 가입하면_기존과_같은_속성의_세션_쿠키() throws Exception {
        String setCookie = registerAndGetCookieHeader("cookie@test.local");

        assertThat(setCookie)
                .startsWith("session=ey")
                .contains("Path=/", "Max-Age=604800", "HttpOnly", "SameSite=Lax")
                .doesNotContain("Secure"); // 로컬 개발(cookie-secure=false)
    }

    @Test
    void 쿠키로_me_조회와_보호된_API_통과() throws Exception {
        Cookie session = new Cookie("session", tokenOf(registerAndGetCookieHeader("me@test.local")));

        mvc.perform(get("/api/auth/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("me@test.local"))
                .andExpect(jsonPath("$.user.id").isNotEmpty());

        mvc.perform(delete(PROTECTED).cookie(session)).andExpect(status().isNotFound());
    }

    @Test
    void 쿠키_없으면_me는_null_보호된_API는_401() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user").isEmpty());

        mvc.perform(delete(PROTECTED))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("인증이 필요합니다."));
    }

    @Test
    void 만료되거나_다른_키로_서명된_토큰은_거부() throws Exception {
        Cookie expired = new Cookie("session",
                sign(encoder, "u1", "x@test.local", Instant.now().minusSeconds(3600)));
        JwtEncoder otherKey = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "a-completely-different-secret-key-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        Cookie forged = new Cookie("session",
                sign(otherKey, "u1", "x@test.local", Instant.now().plusSeconds(3600)));
        Cookie garbage = new Cookie("session", "not-a-jwt");

        for (Cookie bad : new Cookie[] {expired, forged, garbage}) {
            mvc.perform(delete(PROTECTED).cookie(bad))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("인증이 필요합니다."));
            mvc.perform(get("/api/auth/me").cookie(bad))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user").isEmpty());
        }
    }

    @Test
    void 잘못된_쿠키가_있어도_로그인은_됨() throws Exception {
        registerAndGetCookieHeader("relogin@test.local");

        mvc.perform(post("/api/auth/login").cookie(new Cookie("session", "not-a-jwt"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"relogin@test.local\",\"password\":\"password123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void 로그아웃은_쿠키를_지움() throws Exception {
        String setCookie = mvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

        assertThat(setCookie).startsWith("session=;").contains("Max-Age=0", "Path=/", "HttpOnly");
    }
}
