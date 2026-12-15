package com.todoapp.backend.todo;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** lib/kst-dates.ts + lib/todo-category.ts — 한국(Asia/Seoul) 달력 기준 */
@Component
@RequiredArgsConstructor
public class TodoDates {

    public static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private final Clock clock;

    public LocalDate today() {
        return LocalDate.now(clock.withZone(KST));
    }

    /**
     * 이번주 할일 날짜 = 모레. 기존 weekBucketDate 는 같은 주 일요일과 비교하지만
     * 두 분기 모두 모레를 돌려주므로 결과는 항상 모레.
     */
    public static LocalDate weekBucketDate(LocalDate today) {
        return today.plusDays(2);
    }

    /** scheduledDateForNewTodo: 탭 → 날짜 */
    public static LocalDate scheduledDateFor(Category category, LocalDate today) {
        return switch (category) {
            case TODAY -> today;
            case TOMORROW -> today.plusDays(1);
            case WEEK -> weekBucketDate(today);
        };
    }

    /** deriveCategory: 날짜 → 탭. 날짜가 없으면(레거시) today */
    public static Category categoryOf(LocalDate scheduledDate, LocalDate today) {
        if (scheduledDate == null || scheduledDate.equals(today)) {
            return Category.TODAY;
        }
        if (scheduledDate.equals(today.plusDays(1))) {
            return Category.TOMORROW;
        }
        return Category.WEEK;
    }
}
