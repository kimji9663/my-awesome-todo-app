package com.todoapp.backend.todo.dto;

import com.todoapp.backend.todo.Category;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 기존 zod: 모든 필드 선택. 검증 실패 시 메시지는 하나로 통일 */
public record UpdateTodoRequest(
        @Size(min = 1, max = 2000, message = INVALID)
        String text,

        Boolean completed,

        @Pattern(regexp = Category.PATTERN, message = INVALID)
        String category) {

    public static final String INVALID = "입력값을 확인해 주세요.";

    public UpdateTodoRequest {
        text = text == null ? null : text.strip();
    }

    public boolean isEmpty() {
        return text == null && completed == null && category == null;
    }
}
