package com.ehealthcare.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/auth/register (sent by register.html).
 * dob is kept as text because the form sends "" when the field is left empty; AuthService converts it.
 */
public record RegisterRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name can be at most 100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Size(max = 150, message = "Email can be at most 150 characters")
        @Pattern(regexp = "^\\S+@\\S+\\.\\S+$", message = "Enter a valid email address")
        String email,

        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^[0-9]{10}$", message = "Phone must be a 10-digit number")
        String phone,

        @Pattern(regexp = "^(MALE|FEMALE|OTHER)?$", message = "Gender must be MALE, FEMALE or OTHER")
        String gender,

        String dob,

        @NotBlank(message = "Password is required")
        @Size(min = 6, max = 72, message = "Password must be between 6 and 72 characters")
        String password
) {
}
