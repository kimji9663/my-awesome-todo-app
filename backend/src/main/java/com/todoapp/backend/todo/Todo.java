package com.todoapp.backend.todo;

import com.todoapp.backend.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.annotations.UpdateTimestamp;

/** Prisma 모델 Todo 와 같은 구조. */
@Entity
@Table(
        name = "todos",
        indexes = {
            @Index(name = "idx_todos_user_id", columnList = "user_id"),
            @Index(name = "idx_todos_user_id_scheduled_date", columnList = "user_id, scheduled_date")
        })
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Todo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    /** 사용자가 삭제되면 할일도 함께 삭제 (Prisma 의 onDelete: Cascade) */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    /** 기존 앱은 길이 제한이 없어서 varchar(255) 대신 text 타입 */
    @Column(nullable = false, columnDefinition = "text")
    private String text;

    @Column(nullable = false)
    private boolean completed = false;

    /** 레거시: 마이그레이션 전 탭 구분. 이후에는 scheduledDate 만 사용 */
    @Column(nullable = false)
    private String category = "today";

    /** KST 기준 날짜 — 탭/롤링의 기준. JSON 에서는 "YYYY-MM-DD" 문자열 */
    private LocalDate scheduledDate;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Todo(User user, String text, LocalDate scheduledDate) {
        this.user = user;
        this.text = text;
        this.scheduledDate = scheduledDate;
    }
}
