package com.todoapp.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.todoapp.backend.user.User;
import com.todoapp.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** 로컬 PostgreSQL 에서 실행. @Transactional 로 테스트마다 롤백되어 데이터가 남지 않음. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private ResultActions postJson(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void 회원가입_성공시_소문자_이메일로_저장되고_비밀번호는_해시() throws Exception {
        postJson("/api/auth/register", "{\"email\":\"New@Test.Local\",\"password\":\"password123\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.user.email").value("new@test.local"))
                .andExpect(jsonPath("$.user.id").isNotEmpty())
                .andExpect(jsonPath("$.user.password").doesNotExist());

        User saved = users.findByEmail("new@test.local").orElseThrow();
        assertThat(saved.getPassword()).startsWith("$2a$12$").isNotEqualTo("password123");
    }

    @Test
    void 회원가입_중복_이메일은_409() throws Exception {
        String body = "{\"email\":\"dup@test.local\",\"password\":\"password123\"}";
        postJson("/api/auth/register", body).andExpect(status().isOk());
        postJson("/api/auth/register", body.replace("dup@", "DUP@"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("이미 사용 중인 이메일입니다."));
    }

    @Test
    void 검증_메시지는_이메일_먼저() throws Exception {
        postJson("/api/auth/register", "{\"email\":\"nope\",\"password\":\"short\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("올바른 이메일을 입력해 주세요."));
        postJson("/api/auth/register", "{\"email\":\"a@b.co\",\"password\":\"short\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("비밀번호는 8자 이상이어야 합니다."));
        postJson("/api/auth/login", "{\"email\":\"a@b.co\",\"password\":\"\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("비밀번호를 입력해 주세요."));
    }

    @Test
    void 깨진_JSON은_400() throws Exception {
        postJson("/api/auth/login", "{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("잘못된 요청입니다."));
    }

    @Test
    void 로그인_성공과_실패() throws Exception {
        postJson("/api/auth/register", "{\"email\":\"login@test.local\",\"password\":\"password123\"}")
                .andExpect(status().isOk());

        postJson("/api/auth/login", "{\"email\":\" LOGIN@test.local \",\"password\":\"password123\"}")
                .andExpect(status().isBadRequest()); // 앞뒤 공백은 기존 zod 처럼 형식 오류

        postJson("/api/auth/login", "{\"email\":\"LOGIN@test.local\",\"password\":\"password123\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("login@test.local"));

        postJson("/api/auth/login", "{\"email\":\"login@test.local\",\"password\":\"wrong-pass\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("이메일 또는 비밀번호가 올바르지 않습니다."));

        postJson("/api/auth/login", "{\"email\":\"ghost@test.local\",\"password\":\"password123\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("이메일 또는 비밀번호가 올바르지 않습니다."));
    }

    @Test
    void 기존_앱_bcryptjs_해시로도_로그인됨() throws Exception {
        // Next.js 앱의 bcryptjs.hashSync("legacy-pass-123", 12) 결과
        users.saveAndFlush(new User("legacy@test.local",
                "$2b$12$65sf.eXjpRuq.OivSre43.dausxv/2ncwet3Tw85CogqwUlmkPM6O"));

        postJson("/api/auth/login", "{\"email\":\"legacy@test.local\",\"password\":\"legacy-pass-123\"}")
                .andExpect(status().isOk());
    }

    @Test
    void 인증_안된_요청은_401_JSON() throws Exception {
        mvc.perform(get("/api/todos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("인증이 필요합니다."));
    }
}
