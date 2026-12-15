package com.todoapp.backend.todo;

import com.todoapp.backend.common.ApiException;
import com.todoapp.backend.todo.dto.CreateTodoRequest;
import com.todoapp.backend.todo.dto.TodoResponse;
import com.todoapp.backend.todo.dto.UpdateTodoRequest;
import com.todoapp.backend.user.User;
import com.todoapp.backend.user.UserRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** app/api/todos/* 의 동작. userId 는 세션 토큰의 sub */
@Service
@RequiredArgsConstructor
public class TodoService {

    private static final String NOT_FOUND = "할일을 찾을 수 없습니다.";

    private final TodoRepository todos;
    private final UserRepository users;
    private final TodoDates dates;
    private final TodoRoller roller;

    /** 기존 GET 처럼 날짜 넘기기를 먼저 실행한 뒤 조회 */
    @Transactional
    public List<TodoResponse> list(String userId) {
        roller.rollFor(userId);
        LocalDate today = dates.today();
        return todos.findByUser_IdOrderByCompletedAscCreatedAtDesc(userId).stream()
                .map(t -> TodoResponse.of(t, today))
                .toList();
    }

    @Transactional
    public TodoResponse create(String userId, CreateTodoRequest req) {
        // 토큰은 유효하지만 계정이 삭제된 경우
        User user = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."));
        Category category = Category.from(req.category());
        LocalDate today = dates.today();

        Todo todo = new Todo(user, req.text(), TodoDates.scheduledDateFor(category, today));
        todo.setCategory(category.value());
        return TodoResponse.of(todos.saveAndFlush(todo), today);
    }

    @Transactional
    public TodoResponse update(String userId, String todoId, UpdateTodoRequest req) {
        if (req.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "수정할 항목이 없습니다.");
        }
        Todo todo = owned(userId, todoId);
        LocalDate today = dates.today();

        if (req.text() != null) {
            todo.setText(req.text());
        }
        if (req.completed() != null) {
            todo.setCompleted(req.completed());
        }
        if (req.category() != null) {
            // 탭을 옮기면 그 탭 기준 날짜로 다시 잡음
            Category category = Category.from(req.category());
            todo.setCategory(category.value());
            todo.setScheduledDate(TodoDates.scheduledDateFor(category, today));
        }
        return TodoResponse.of(todos.saveAndFlush(todo), today);
    }

    @Transactional
    public void delete(String userId, String todoId) {
        todos.delete(owned(userId, todoId));
    }

    /** 남의 할일이거나 없는 id 면 404 */
    private Todo owned(String userId, String todoId) {
        return todos.findByIdAndUser_Id(todoId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, NOT_FOUND));
    }
}
