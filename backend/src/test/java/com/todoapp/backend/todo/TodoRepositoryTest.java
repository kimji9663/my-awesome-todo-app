package com.todoapp.backend.todo;

import static org.assertj.core.api.Assertions.assertThat;

import com.todoapp.backend.user.User;
import com.todoapp.backend.user.UserRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

/**
 * 로컬 PostgreSQL(todo DB)에서 실행. 각 테스트는 끝나면 롤백되어 데이터가 남지 않음.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TodoRepositoryTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    @Autowired UserRepository users;
    @Autowired TodoRepository todos;
    @Autowired EntityManager em;

    User me;
    User other;

    @BeforeEach
    void setUp() {
        me = users.save(new User("me@test.local", "hash"));
        other = users.save(new User("other@test.local", "hash"));
    }

    private Todo todo(User owner, String text, LocalDate date, boolean completed) {
        Todo t = new Todo(owner, text, date);
        t.setCompleted(completed);
        return todos.saveAndFlush(t);
    }

    @Test
    void 이메일로_사용자_조회() {
        assertThat(users.findByEmail("me@test.local")).map(User::getId).contains(me.getId());
        assertThat(users.existsByEmail("me@test.local")).isTrue();
        assertThat(users.existsByEmail("nobody@test.local")).isFalse();
    }

    @Test
    void 목록은_미완료_먼저_그다음_최신순이고_본인것만() throws InterruptedException {
        todo(me, "완료", TODAY, true);
        Thread.sleep(5);
        todo(me, "오래된 미완료", TODAY, false);
        Thread.sleep(5);
        todo(me, "새 미완료", TODAY, false);
        todo(other, "남의 것", TODAY, false);

        List<String> texts = todos.findByUser_IdOrderByCompletedAscCreatedAtDesc(me.getId())
                .stream().map(Todo::getText).toList();

        assertThat(texts).containsExactly("새 미완료", "오래된 미완료", "완료");
    }

    @Test
    void 남의_할일은_id로_찾아도_안나옴() {
        Todo mine = todo(me, "내 것", TODAY, false);

        assertThat(todos.findByIdAndUser_Id(mine.getId(), me.getId())).isPresent();
        assertThat(todos.findByIdAndUser_Id(mine.getId(), other.getId())).isEmpty();
    }

    @Test
    void 날짜_넘기기_쿼리() {
        Todo doneYesterday = todo(me, "어제 완료", TODAY.minusDays(1), true);
        Todo doneToday = todo(me, "오늘 완료", TODAY, true);
        Todo leftYesterday = todo(me, "어제 미완료", TODAY.minusDays(1), false);
        Todo leftOld = todo(me, "3일 전 미완료", TODAY.minusDays(3), false);
        Todo otherDone = todo(other, "남의 어제 완료", TODAY.minusDays(1), true);
        LocalDate weekTarget = TODAY.plusDays(2);
        Instant now = Instant.now();

        assertThat(todos.deleteCompletedBefore(me.getId(), TODAY)).isEqualTo(1);
        assertThat(todos.moveIncomplete(me.getId(), TODAY.minusDays(1), TODAY, now)).isEqualTo(1);
        assertThat(todos.moveIncompleteOnOrBefore(me.getId(), TODAY.minusDays(2), weekTarget, now))
                .isEqualTo(1);

        assertThat(todos.findById(doneYesterday.getId())).isEmpty();
        assertThat(todos.findById(doneToday.getId())).isPresent();
        assertThat(todos.findById(leftYesterday.getId()).orElseThrow().getScheduledDate()).isEqualTo(TODAY);
        assertThat(todos.findById(leftOld.getId()).orElseThrow().getScheduledDate()).isEqualTo(weekTarget);
        assertThat(todos.findById(otherDone.getId())).isPresent();
    }

    @Test
    void 사용자_삭제시_할일도_DB에서_삭제() {
        Todo mine = todo(me, "내 것", TODAY, false);
        em.createQuery("delete from User u where u.id = :id").setParameter("id", me.getId()).executeUpdate();
        em.clear();

        assertThat(todos.findById(mine.getId())).isEmpty();
    }

    @Test
    void 날짜_없는_레거시_행_조회() {
        todo(me, "레거시", null, false);
        todo(me, "새 것", TODAY, false);

        assertThat(todos.findByUser_IdAndScheduledDateIsNull(me.getId()))
                .extracting(Todo::getText).containsExactly("레거시");
    }
}
