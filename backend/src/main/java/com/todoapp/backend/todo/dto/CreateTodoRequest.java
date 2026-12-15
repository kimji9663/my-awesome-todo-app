package com.todoapp.backend.todo.dto;

import com.todoapp.backend.todo.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 기존 zod: text.trim().min(1).max(2000), category enum */
public record CreateTodoRequest(
        @NotBlank(message = "할일 내용을 입력해 주세요.")
        @Size(max = 2000, message = "할일은 2000자 이하로 입력해 주세요.")
        String text,

        @NotNull(message = "카테고리를 확인해 주세요.")
        @Pattern(regexp = Category.PATTERN, message = "카테고리를 확인해 주세요.")
        String category) {

    /** zod 의 .trim() 처럼 앞뒤 공백을 지운 뒤 검증·저장 */
    public CreateTodoRequest {
        text = text == null ? null : text.strip();
    }
}
