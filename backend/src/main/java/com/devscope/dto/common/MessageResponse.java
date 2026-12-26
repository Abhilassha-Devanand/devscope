package com.devscope.dto.common;

public record MessageResponse(String message, String devResetToken) {
    public MessageResponse(String message) {
        this(message, null);
    }
}
