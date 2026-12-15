package com.todoapp.backend.todo;

import static org.assertj.core.api.Assertions.assertThat;

import com.todoapp.backend.user.User;
import com.todoapp.backend.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

/**
 * 날짜를 고정해 rollTodosForUser 규칙 확인. 로컬 PostgreSQL 에서 실행, 테스트마다 롤백.
 *
 * <p>고정 시각 2026-12-15T15:30Z = 한국 시간 2026-12-16 00:30 → 오늘은 12월 16일.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TodoRollerTest {

    private static final Instant NOW = Instant.parse("2026-12-15T15:30:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    @Autowired TodoRepository todos;
    @Autowired UserRepository users;

    TodoRoller roller;
    User me;
    User other;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        roller = new TodoRoller(todos, new TodoDates(clock), clock);
        me = users.save(new User("roll-me@test.local", "hash"));
        other = users.save(new User("roll-other@test.local", "hash"));
    }

    private Todo todo(User owner, LocalDate date, boolean completed) {
        Todo t = new Todo(owner, "할일", date);
        t.setCompleted(completed);
        return todos.saveAndFlush(t);
    }

    private LocalDate dateOf(Todo t) {
        return todos.findById(t.getId()).orElseThrow().getScheduledDate();
    }

    @Test
    void 오늘은_한국_시간_기준() {
        assertThat(new TodoDates(Clock.fixed(NOW, ZoneOffset.UTC)).today()).isEqualTo(TODAY);
    }

    @Test
    void 지난_날짜의_완료_항목은_삭제_오늘_이후는_유지() {
        Todo yesterday = todo(me, TODAY.minusDays(1), true);
        Todo lastWeek = todo(me, TODAY.minusDays(7), true);
        Todo today = todo(me, TODAY, true);
        Todo tomorrow = todo(me, TODAY.plusDays(1), true);

        roller.rollFor(me.getId());

        assertThat(todos.findById(yesterday.getId())).isEmpty();
        assertThat(todos.findById(lastWeek.getId())).isEmpty();
        assertThat(todos.findById(today.getId())).isPresent();
        assertThat(todos.findById(tomorrow.getId())).isPresent();
    }

    @Test
    void 어제_미완료는_오늘로_그보다_오래된_미완료는_모레로() {
        Todo yesterday = todo(me, TODAY.minusDays(1), false);
        Todo twoDaysAgo = todo(me, TODAY.minusDays(2), false);
        Todo lastMonth = todo(me, TODAY.minusDays(30), false);
        Todo today = todo(me, TODAY, false);
        Todo tomorrow = todo(me, TODAY.plusDays(1), false);
        Todo nextWeek = todo(me, TODAY.plusDays(5), false);

        roller.rollFor(me.getId());

        assertThat(dateOf(yesterday)).isEqualTo(TODAY);
        assertThat(dateOf(twoDaysAgo)).isEqualTo(TODAY.plusDays(2));
        assertThat(dateOf(lastMonth)).isEqualTo(TODAY.plusDays(2));
        assertThat(dateOf(today)).isEqualTo(TODAY);
        assertThat(dateOf(tomorrow)).isEqualTo(TODAY.plusDays(1));
        assertThat(dateOf(nextWeek)).isEqualTo(TODAY.plusDays(5));
    }

    @Test
    void 옮긴_항목은_수정_시각이_갱신됨() {
        Todo yesterday = todo(me, TODAY.minusDays(1), false);

        roller.rollFor(me.getId());

        assertThat(todos.findById(yesterday.getId()).orElseThrow().getUpdatedAt()).isEqualTo(NOW);
    }

    @Test
    void 날짜_없는_레거시_행은_category로_날짜를_채움() {
        Todo legacyToday = todo(me, null, false);
        Todo legacyTomorrow = todo(me, null, false);
        legacyTomorrow.setCategory("tomorrow");
        Todo legacyWeek = todo(me, null, false);
        legacyWeek.setCategory("week");
        Todo legacyOdd = todo(me, null, false);
        legacyOdd.setCategory("something-else");
        todos.flush();

        roller.rollFor(me.getId());

        assertThat(dateOf(legacyToday)).isEqualTo(TODAY);
        assertThat(dateOf(legacyTomorrow)).isEqualTo(TODAY.plusDays(1));
        assertThat(dateOf(legacyWeek)).isEqualTo(TODAY.plusDays(2));
        assertThat(dateOf(legacyOdd)).isEqualTo(TODAY);
    }

    @Test
    void 다른_사용자_할일은_건드리지_않음() {
        Todo othersDone = todo(other, TODAY.minusDays(1), true);
        Todo othersLeft = todo(other, TODAY.minusDays(1), false);

        roller.rollFor(me.getId());

        assertThat(todos.findById(othersDone.getId())).isPresent();
        assertThat(dateOf(othersLeft)).isEqualTo(TODAY.minusDays(1));
    }

    @Test
    void 여러_번_실행해도_결과가_같음() {
        Todo yesterday = todo(me, TODAY.minusDays(1), false);
        Todo old = todo(me, TODAY.minusDays(3), false);

        roller.rollFor(me.getId());
        roller.rollFor(me.getId());

        assertThat(dateOf(yesterday)).isEqualTo(TODAY);
        assertThat(dateOf(old)).isEqualTo(TODAY.plusDays(2));
    }
}
