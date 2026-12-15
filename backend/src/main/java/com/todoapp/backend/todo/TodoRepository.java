package com.todoapp.backend.todo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TodoRepository extends JpaRepository<Todo, String> {

    /** GET /api/todos — 미완료 먼저, 최신순 */
    List<Todo> findByUser_IdOrderByCompletedAscCreatedAtDesc(String userId);

    /** PATCH·DELETE /api/todos/{id} — 본인 할일만 */
    Optional<Todo> findByIdAndUser_Id(String id, String userId);

    /** 레거시: scheduledDate 가 비어 있는 행 채우기 (backfillScheduledDate) */
    List<Todo> findByUser_IdAndScheduledDateIsNull(String userId);

    // ---- 날짜 넘기기 (lib/todo-roll.ts rollTodosForUser) ----
    // 일괄 쿼리는 @UpdateTimestamp 가 적용되지 않아 updatedAt 을 직접 넣음

    /** 오늘 이전 날짜로 완료된 항목 삭제 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Todo t
            where t.user.id = :userId and t.completed = true and t.scheduledDate < :today
            """)
    int deleteCompletedBefore(@Param("userId") String userId, @Param("today") LocalDate today);

    /** 어제 미완료 → 오늘 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Todo t set t.scheduledDate = :to, t.updatedAt = :now
            where t.user.id = :userId and t.completed = false and t.scheduledDate = :from
            """)
    int moveIncomplete(
            @Param("userId") String userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("now") Instant now);

    /** 전전일 이전 미완료 → 이번주 할일 날짜 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Todo t set t.scheduledDate = :to, t.updatedAt = :now
            where t.user.id = :userId and t.completed = false and t.scheduledDate <= :onOrBefore
            """)
    int moveIncompleteOnOrBefore(
            @Param("userId") String userId,
            @Param("onOrBefore") LocalDate onOrBefore,
            @Param("to") LocalDate to,
            @Param("now") Instant now);
}
