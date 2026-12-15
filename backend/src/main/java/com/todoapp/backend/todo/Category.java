package com.todoapp.backend.todo;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

/** 탭 구분 — JSON 에서는 "today" | "tomorrow" | "week" */
public enum Category {
    TODAY, TOMORROW, WEEK;

    public static final String PATTERN = "today|tomorrow|week";

    @JsonValue
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** PATTERN 검증을 통과한 문자열만 넘어옴 */
    public static Category from(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }
}
