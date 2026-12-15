package com.todoapp.backend.todo.dto;

/** POST·PATCH /api/todos — { "todo": {...} } */
public record TodoItemResponse(TodoResponse todo) {}
