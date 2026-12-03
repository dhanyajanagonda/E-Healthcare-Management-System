package com.ehealthcare.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/auth/login (sent by login.html). */
public record LoginRequest(
        @NotBlank(message = "Email is required") String email,
        @NotBlank(message = "Password is required") String password
) {
}
