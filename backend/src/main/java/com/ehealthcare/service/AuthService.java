package com.ehealthcare.service;

import com.ehealthcare.dto.AuthResponse;
import com.ehealthcare.dto.LoginRequest;
import com.ehealthcare.dto.RegisterRequest;
import com.ehealthcare.dto.ResetPasswordRequest;
import com.ehealthcare.entity.Role;
import com.ehealthcare.entity.User;
import com.ehealthcare.exception.ApiException;
import com.ehealthcare.repository.UserRepository;
import com.ehealthcare.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;

/** The business rules of registration and login. */
@Service
public class AuthService {

    // BCrypt only reads the first 72 bytes of a password, so longer ones are rejected up front.
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    // Used to spend the same time on "unknown email" as on "wrong password", so attackers cannot tell them apart.
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    /** Public registration always creates a PATIENT. Doctors are added by the administrator later. */
    public void register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        if (req.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is too long");
        }

        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPassword(encoder.encode(req.password()));   // only the BCrypt hash is stored
        user.setPhone(req.phone().trim());
        user.setGender(blankToNull(req.gender()));
        user.setDob(parseDob(req.dob()));
        user.setRole(Role.PATIENT);
        user.setActive(true);
        users.save(user);
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (req.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw invalidCredentials();
        }

        Optional<User> found = users.findByEmailIgnoreCase(email);
        boolean passwordOk = encoder.matches(req.password(), found.map(User::getPassword).orElse(dummyHash));
        if (found.isEmpty() || !passwordOk) {
            throw invalidCredentials();
        }

        User user = found.get();
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Contact the administrator.");
        }
        return new AuthResponse(
                jwtService.createToken(user),
                new AuthResponse.UserSummary(user.getId(), user.getName(), user.getEmail(), user.getRole().name()));
    }

    /**
     * "Forgot password" without email: the patient or doctor proves who they are with the phone number
     * saved on the account. The administrator account cannot be reset this way.
     */
    public void resetPassword(ResetPasswordRequest req) {
        ApiException mismatch = new ApiException(HttpStatus.BAD_REQUEST,
                "Email and registered phone number do not match any account");
        if (req.newPassword().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is too long");
        }
        User user = users.findByEmailIgnoreCase(req.email().trim().toLowerCase(Locale.ROOT)).orElse(null);
        if (user == null || user.getRole() == Role.ADMIN || user.getPhone() == null
                || !user.getPhone().equals(req.phone().trim())) {
            throw mismatch;
        }
        user.setPassword(encoder.encode(req.newPassword()));
        users.save(user);
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static LocalDate parseDob(String dob) {
        if (dob == null || dob.isBlank()) {
            return null;
        }
        LocalDate date;
        try {
            date = LocalDate.parse(dob.trim());   // expects YYYY-MM-DD, which is what <input type="date"> sends
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Date of birth must be in YYYY-MM-DD format");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Date of birth cannot be in the future");
        }
        return date;
    }
}
