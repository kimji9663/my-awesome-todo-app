package com.todoapp.backend.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** Spring 기본 에러 형식 대신 모두 { "error": "..." } 로 나가는지. 로컬 PostgreSQL, 롤백. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ErrorResponseTest {

    @Autowired MockMvc mvc;
    @Autowired GlobalExceptionHandler handler;

    Cookie session;

    @BeforeEach
    void setUp() throws Exception {
        String setCookie = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"errors@test.local\",\"password\":\"password123\"}"))
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);
        session = new Cookie("session", setCookie.substring("session=".length(), setCookie.indexOf(';')));
    }

    private void expectError(MockHttpServletRequestBuilder req, HttpStatus status, String message)
            throws Exception {
        mvc.perform(req.cookie(session))
                .andExpect(status().is(status.value()))
                .andExpect(jsonPath("$.error").value(message))
                .andExpect(jsonPath("$.timestamp").doesNotExist());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
        return req.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    void 없는_경로는_404() throws Exception {
        expectError(get("/api/nope"), HttpStatus.NOT_FOUND, "요청한 경로를 찾을 수 없습니다.");
    }

    @Test
    void 지원하지_않는_메서드는_405와_Allow_헤더() throws Exception {
        expectError(get("/api/auth/login"), HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다.");
        mvc.perform(json(put("/api/todos/x"), "{}").cookie(session))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists(HttpHeaders.ALLOW));
    }

    @Test
    void JSON이_아닌_Content_Type은_400() throws Exception {
        expectError(post("/api/todos").contentType(MediaType.TEXT_PLAIN).content("hi"),
                HttpStatus.BAD_REQUEST, "잘못된 요청입니다.");
    }

    @Test
    void 타입이_틀린_값은_바꾸지_않고_400() throws Exception {
        expectError(json(post("/api/todos"), "{\"text\":123,\"category\":\"today\"}"),
                HttpStatus.BAD_REQUEST, "잘못된 요청입니다.");
        expectError(json(post("/api/todos"), "{\"text\":true,\"category\":\"today\"}"),
                HttpStatus.BAD_REQUEST, "잘못된 요청입니다.");
        expectError(json(patch("/api/todos/x"), "{\"completed\":\"true\"}"),
                HttpStatus.BAD_REQUEST, "잘못된 요청입니다.");
        expectError(json(patch("/api/todos/x"), "{\"completed\":1}"),
                HttpStatus.BAD_REQUEST, "잘못된 요청입니다.");
        expectError(json(post("/api/auth/login"), "{\"email\":123,\"password\":\"x\"}"),
                HttpStatus.BAD_REQUEST, "잘못된 요청입니다.");
    }

    @Test
    void error_경로를_직접_불러도_JSON() throws Exception {
        expectError(get("/error"), HttpStatus.NOT_FOUND, "요청한 경로를 찾을 수 없습니다.");
    }

    @Test
    void 예상못한_예외는_500이고_내부_메시지는_숨김() {
        var res = handler.handleOther(new IllegalStateException("db password is ..."));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody()).containsEntry("error", "서버 오류가 발생했습니다.");
    }
}
