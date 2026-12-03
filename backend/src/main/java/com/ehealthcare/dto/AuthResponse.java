package com.ehealthcare.dto;

/**
 * Response of POST /api/auth/login: { "token": "...", "user": { id, name, email, role } }.
 * The frontend stores both and uses "role" to decide which dashboard to open.
 */
public record AuthResponse(String token, UserSummary user) {

    public record UserSummary(Long id, String name, String email, String role) {
    }
}
