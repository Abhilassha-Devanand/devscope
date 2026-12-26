package com.devscope.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record ChatMessageRequest(
    String sessionId,
    @NotBlank(message = "Message cannot be empty")
    @Size(min = 2, max = 2000)
    String message
) {}
