package com.todoapp.backend.auth.dto;

import com.todoapp.backend.user.User;

public record UserResponse(String id, String email) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail());
    }
}
