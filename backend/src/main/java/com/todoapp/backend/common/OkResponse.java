package com.todoapp.backend.common;

public record OkResponse(boolean ok) {
    public static final OkResponse OK = new OkResponse(true);
}
