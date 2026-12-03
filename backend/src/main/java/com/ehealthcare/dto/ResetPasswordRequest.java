package com.ehealthcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/auth/reset-password. */
public record ResetPasswordRequest(
        @NotBlank(message = "Email is required") String email,
        @NotBlank(message = "Registered phone number is required") String phone,
        @NotBlank(message = "New password is required")
        @Size(min = 6, max = 72, message = "Password must be 6 to 72 characters") String newPassword) {
}
