package com.todoapp.backend.todo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.todoapp.backend.user.UserRepository;
import jakarta.servlet.http.Cookie;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

/** 로컬 PostgreSQL 에서 실행. @Transactional 로 테스트마다 롤백. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TodoControllerTest {

    @Autowired MockMvc mvc;
    @Autowired TodoRepository todos;
    @Autowired UserRepository users;
    @Autowired TodoDates dates;

    Cookie me;
    Cookie other;
    LocalDate today;

    @BeforeEach
    void setUp() throws Exception {
        me = signUp("todo-me@test.local");
        other = signUp("todo-other@test.local");
        today = dates.today();
    }

    private Cookie signUp(String email) throws Exception {
        String setCookie = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);
        return new Cookie("session", setCookie.substring("session=".length(), setCookie.indexOf(';')));
    }

    private ResultActions send(MockHttpServletRequestBuilder req, Cookie who, String body) throws Exception {
        if (who != null) {
            req.cookie(who);
        }
        if (body != null) {
            req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(req);
    }

    private String create(Cookie who, String text, String category) throws Exception {
        String json = send(post("/api/todos"), who,
                        "{\"text\":\"" + text + "\",\"category\":\"" + category + "\"}")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.todo.id");
    }

    private LocalDate scheduledDateOf(String id) {
        return todos.findById(id).orElseThrow().getScheduledDate();
    }

    @Test
    void 탭별로_만들면_날짜가_오늘_내일_모레() throws Exception {
        send(post("/api/todos"), me, "{\"text\":\"  우유 사기  \",\"category\":\"today\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todo.text").value("우유 사기"))
                .andExpect(jsonPath("$.todo.completed").value(false))
                .andExpect(jsonPath("$.todo.category").value("today"))
                .andExpect(jsonPath("$.todo.id").isNotEmpty())
                .andExpect(jsonPath("$.todo.scheduledDate").doesNotExist());

        String tomorrow = create(me, "내일 할 일", "tomorrow");
        String week = create(me, "이번주 할 일", "week");

        assertThat(scheduledDateOf(tomorrow)).isEqualTo(today.plusDays(1));
        assertThat(scheduledDateOf(week)).isEqualTo(today.plusDays(2));
        assertThat(todos.findById(week).orElseThrow().getCategory()).isEqualTo("week");
    }

    @Test
    void 목록은_본인것만_미완료_먼저_최신순() throws Exception {
        String first = create(me, "첫번째", "today");
        create(me, "두번째", "tomorrow");
        create(other, "남의 것", "today");
        send(patch("/api/todos/" + first), me, "{\"completed\":true}").andExpect(status().isOk());

        send(get("/api/todos"), me, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todos.length()").value(2))
                .andExpect(jsonPath("$.todos[0].text").value("두번째"))
                .andExpect(jsonPath("$.todos[0].category").value("tomorrow"))
                .andExpect(jsonPath("$.todos[1].text").value("첫번째"))
                .andExpect(jsonPath("$.todos[1].completed").value(true));
    }

    @Test
    void 수정_텍스트_완료_탭이동() throws Exception {
        String id = create(me, "원래", "today");

        send(patch("/api/todos/" + id), me, "{\"text\":\" 바뀜 \",\"completed\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todo.text").value("바뀜"))
                .andExpect(jsonPath("$.todo.completed").value(true))
                .andExpect(jsonPath("$.todo.category").value("today"));

        send(patch("/api/todos/" + id), me, "{\"category\":\"week\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.todo.category").value("week"))
                .andExpect(jsonPath("$.todo.text").value("바뀜"));
        assertThat(scheduledDateOf(id)).isEqualTo(today.plusDays(2));
    }

    @Test
    void 삭제후_다시_삭제하면_404() throws Exception {
        String id = create(me, "지울 것", "today");

        send(delete("/api/todos/" + id), me, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));
        assertThat(todos.findById(id)).isEmpty();

        send(delete("/api/todos/" + id), me, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("할일을 찾을 수 없습니다."));
    }

    @Test
    void 남의_할일은_수정_삭제_안됨() throws Exception {
        String id = create(other, "남의 것", "today");

        send(patch("/api/todos/" + id), me, "{\"completed\":true}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("할일을 찾을 수 없습니다."));
        send(delete("/api/todos/" + id), me, null).andExpect(status().isNotFound());

        assertThat(todos.findById(id).orElseThrow().isCompleted()).isFalse();
    }

    @Test
    void 생성_검증_메시지() throws Exception {
        send(post("/api/todos"), me, "{\"text\":\"   \",\"category\":\"nope\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("할일 내용을 입력해 주세요."));
        send(post("/api/todos"), me, "{\"text\":\"ok\",\"category\":\"nope\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("카테고리를 확인해 주세요."));
        send(post("/api/todos"), me, "{\"text\":\"ok\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("카테고리를 확인해 주세요."));
        send(post("/api/todos"), me, "{\"text\":\"" + "가".repeat(2001) + "\",\"category\":\"today\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("할일은 2000자 이하로 입력해 주세요."));
        send(post("/api/todos"), me, "{\"text\":\"" + "가".repeat(2000) + "\",\"category\":\"today\"}")
                .andExpect(status().isOk());
        send(post("/api/todos"), me, "not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("잘못된 요청입니다."));
    }

    @Test
    void 수정_검증_메시지() throws Exception {
        String id = create(me, "원래", "today");

        send(patch("/api/todos/" + id), me, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("수정할 항목이 없습니다."));
        send(patch("/api/todos/" + id), me, "{\"text\":\"  \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("입력값을 확인해 주세요."));
        send(patch("/api/todos/" + id), me, "{\"category\":\"nope\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("입력값을 확인해 주세요."));
        send(patch("/api/todos/does-not-exist"), me, "{\"completed\":true}")
                .andExpect(status().isNotFound());
    }

    @Test
    void 날짜_없는_레거시_행은_조회시_category로_날짜가_채워짐() throws Exception {
        String id = create(me, "레거시", "week");
        todos.findById(id).orElseThrow().setScheduledDate(null);
        todos.flush();

        send(get("/api/todos"), me, null)
                .andExpect(jsonPath("$.todos[0].category").value("week"));
        assertThat(scheduledDateOf(id)).isEqualTo(today.plusDays(2));
    }

    @Test
    void 목록_조회시_날짜_넘기기가_먼저_실행됨() throws Exception {
        String doneYesterday = create(me, "어제 끝낸 것", "today");
        String leftYesterday = create(me, "어제 못한 것", "tomorrow");
        Todo done = todos.findById(doneYesterday).orElseThrow();
        done.setCompleted(true);
        done.setScheduledDate(today.minusDays(1));
        todos.findById(leftYesterday).orElseThrow().setScheduledDate(today.minusDays(1));
        todos.flush();

        send(get("/api/todos"), me, null)
                .andExpect(jsonPath("$.todos.length()").value(1))
                .andExpect(jsonPath("$.todos[0].text").value("어제 못한 것"))
                .andExpect(jsonPath("$.todos[0].category").value("today"));
        assertThat(todos.findById(doneYesterday)).isEmpty();
    }

    @Test
    void 로그인_안하면_모두_401() throws Exception {
        send(get("/api/todos"), null, null).andExpect(status().isUnauthorized());
        send(post("/api/todos"), null, "{\"text\":\"a\",\"category\":\"today\"}")
                .andExpect(status().isUnauthorized());
        send(patch("/api/todos/x"), null, "{\"completed\":true}").andExpect(status().isUnauthorized());
        send(delete("/api/todos/x"), null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("인증이 필요합니다."));
    }
}
