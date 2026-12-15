package com.todoapp.backend.todo;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * lib/todo-roll.ts 의 rollTodosForUser — 할일 목록을 불러올 때마다 먼저 실행.
 *
 * <ul>
 *   <li>날짜가 비어 있는 레거시 행은 category 로 날짜를 채움
 *   <li>오늘(KST) 이전 날짜로 완료된 항목 삭제 (어제 완료분 포함)
 *   <li>어제 미완료 → 오늘
 *   <li>전전일 이전 미완료 → 이번주 할일 날짜(모레)
 *   <li>내일로 잡힌 항목은 날짜가 지나면 scheduledDate == 오늘이 되어 오늘 탭에 표시됨
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class TodoRoller {

    private final TodoRepository todos;
    private final TodoDates dates;
    private final Clock clock;

    @Transactional
    public void rollFor(String userId) {
        LocalDate today = dates.today();
        Instant now = clock.instant();

        backfillScheduledDate(userId, today);

        todos.deleteCompletedBefore(userId, today);
        todos.moveIncomplete(userId, today.minusDays(1), today, now);
        todos.moveIncompleteOnOrBefore(userId, today.minusDays(2), TodoDates.weekBucketDate(today), now);
    }

    /** 레거시: category 만 있는 행 (tomorrow/week 외의 값은 today 로 취급) */
    private void backfillScheduledDate(String userId, LocalDate today) {
        for (Todo t : todos.findByUser_IdAndScheduledDateIsNull(userId)) {
            Category tab = switch (t.getCategory()) {
                case "tomorrow" -> Category.TOMORROW;
                case "week" -> Category.WEEK;
                default -> Category.TODAY;
            };
            t.setScheduledDate(TodoDates.scheduledDateFor(tab, today));
        }
        todos.flush();
    }
}
