package com.devscope.dto.platforms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConnectHandleRequest(
    @NotBlank(message = "Platform handle or username is required")
    @Size(min = 1, max = 100, message = "Handle must be between 1 and 100 characters")
    String handle
) {}
