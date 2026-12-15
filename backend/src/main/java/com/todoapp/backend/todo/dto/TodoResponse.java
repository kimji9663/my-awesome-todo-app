package com.todoapp.backend.todo.dto;

import com.todoapp.backend.todo.Category;
import com.todoapp.backend.todo.Todo;
import com.todoapp.backend.todo.TodoDates;
import java.time.LocalDate;

/** lib/todo-serialize.ts — 프론트에는 날짜 대신 오늘 기준 탭을 보냄 */
public record TodoResponse(String id, String text, boolean completed, Category category) {

    public static TodoResponse of(Todo t, LocalDate today) {
        return new TodoResponse(t.getId(), t.getText(), t.isCompleted(),
                TodoDates.categoryOf(t.getScheduledDate(), today));
    }
}
