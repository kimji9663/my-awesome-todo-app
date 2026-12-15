package com.todoapp.backend.todo;

import com.todoapp.backend.common.OkResponse;
import com.todoapp.backend.todo.dto.CreateTodoRequest;
import com.todoapp.backend.todo.dto.TodoItemResponse;
import com.todoapp.backend.todo.dto.TodoListResponse;
import com.todoapp.backend.todo.dto.UpdateTodoRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 기존 app/api/todos/* 와 같은 요청·응답. 로그인(session 쿠키) 필요 */
@RestController
@RequestMapping("/api/todos")
@RequiredArgsConstructor
public class TodoController {

    private final TodoService todoService;

    @GetMapping
    public TodoListResponse list(@AuthenticationPrincipal Jwt session) {
        return new TodoListResponse(todoService.list(session.getSubject()));
    }

    /** 기존처럼 생성도 200 으로 응답 */
    @PostMapping
    public TodoItemResponse create(
            @AuthenticationPrincipal Jwt session, @Valid @RequestBody CreateTodoRequest req) {
        return new TodoItemResponse(todoService.create(session.getSubject(), req));
    }

    @PatchMapping("/{id}")
    public TodoItemResponse update(
            @AuthenticationPrincipal Jwt session,
            @PathVariable String id,
            @Valid @RequestBody UpdateTodoRequest req) {
        return new TodoItemResponse(todoService.update(session.getSubject(), id, req));
    }

    @DeleteMapping("/{id}")
    public OkResponse delete(@AuthenticationPrincipal Jwt session, @PathVariable String id) {
        todoService.delete(session.getSubject(), id);
        return OkResponse.OK;
    }
}
