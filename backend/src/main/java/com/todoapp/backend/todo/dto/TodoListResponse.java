package com.todoapp.backend.todo.dto;

import java.util.List;

/** GET /api/todos — { "todos": [...] } */
public record TodoListResponse(List<TodoResponse> todos) {}
