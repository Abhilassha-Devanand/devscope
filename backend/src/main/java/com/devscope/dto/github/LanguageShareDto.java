package com.devscope.dto.github;

import java.math.BigDecimal;

public record LanguageShareDto(
    String language,
    long bytes,
    BigDecimal percentage
) {}
