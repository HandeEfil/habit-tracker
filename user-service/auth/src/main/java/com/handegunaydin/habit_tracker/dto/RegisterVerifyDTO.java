package com.handegunaydin.habit_tracker.dto;

import jakarta.validation.constraints.NotBlank;

public record RegisterVerifyDTO(
        @NotBlank
        String rawToken,
        @NotBlank
        String password
) {
}
