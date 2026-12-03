package com.ehealthcare.util;

import com.ehealthcare.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Small helpers to read and check values from JSON request bodies (kept simple on purpose). */
public final class Req {

    private static final Pattern PHONE = Pattern.compile("^[0-9]{10}$");
    private static final Pattern EMAIL = Pattern.compile("^\\S+@\\S+\\.\\S+$");

    private Req() {
    }

    public static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    /** A missing body becomes an empty map. */
    public static Map<String, Object> safe(Map<String, Object> body) {
        return body == null ? new HashMap<String, Object>() : body;
    }

    /** Trimmed text, or null when the key is missing / null. */
    public static String text(Map<String, Object> b, String key) {
        Object v = b.get(key);
        if (v == null) {
            return null;
        }
        return String.valueOf(v).trim();
    }

    public static String required(Map<String, Object> b, String key, String label, int max) {
        String s = text(b, key);
        if (s == null || s.isEmpty()) {
            throw bad(label + " is required");
        }
        if (s.length() > max) {
            throw bad(label + " must be at most " + max + " characters");
        }
        return s;
    }

    /** Optional text: returns "" when missing. */
    public static String optional(Map<String, Object> b, String key, String label, int max) {
        String s = text(b, key);
        if (s == null) {
            return "";
        }
        if (s.length() > max) {
            throw bad(label + " must be at most " + max + " characters");
        }
        return s;
    }

    public static String email(Map<String, Object> b) {
        String s = required(b, "email", "Email", 150).toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(s).matches()) {
            throw bad("Enter a valid email address");
        }
        return s;
    }

    /** 10-digit phone, or null when empty. */
    public static String phone(Map<String, Object> b, String key) {
        String s = text(b, key);
        if (s == null || s.isEmpty()) {
            return null;
        }
        if (!PHONE.matcher(s).matches()) {
            throw bad("Phone number must be exactly 10 digits");
        }
        return s;
    }

    /** MALE / FEMALE / OTHER, or null when empty. */
    public static String gender(Map<String, Object> b, String key) {
        String s = text(b, key);
        if (s == null || s.isEmpty()) {
            return null;
        }
        String g = s.toUpperCase(Locale.ROOT);
        if (!g.equals("MALE") && !g.equals("FEMALE") && !g.equals("OTHER")) {
            throw bad("Gender must be MALE, FEMALE or OTHER");
        }
        return g;
    }

    /** Date of birth (YYYY-MM-DD, not in the future), or null when empty. */
    public static LocalDate dob(Map<String, Object> b, String key) {
        String s = text(b, key);
        if (s == null || s.isEmpty()) {
            return null;
        }
        LocalDate d = date(s, "Date of birth");
        if (d.isAfter(LocalDate.now())) {
            throw bad("Date of birth cannot be in the future");
        }
        return d;
    }

    public static LocalDate date(String s, String label) {
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw bad(label + " must be in YYYY-MM-DD format");
        }
    }

    public static LocalDate requiredDate(Map<String, Object> b, String key, String label) {
        String s = text(b, key);
        if (s == null || s.isEmpty()) {
            throw bad(label + " is required");
        }
        return date(s, label);
    }

    public static LocalTime requiredTime(Map<String, Object> b, String key, String label) {
        String s = text(b, key);
        if (s == null || s.isEmpty()) {
            throw bad(label + " is required");
        }
        try {
            return LocalTime.parse(s);
        } catch (DateTimeParseException e) {
            throw bad(label + " must be in HH:mm format");
        }
    }

    /** A number, or null when missing / blank. */
    public static Double number(Map<String, Object> b, String key, String label) {
        Object v = b.get(key);
        if (v == null) {
            return null;
        }
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            throw bad(label + " must be a number");
        }
    }

    /** A whole number, or null when missing / blank. */
    public static Integer integer(Map<String, Object> b, String key, String label) {
        Double d = number(b, key, label);
        if (d == null) {
            return null;
        }
        if (d != Math.floor(d) || Math.abs(d) > 1_000_000_000d) {
            throw bad(label + " must be a whole number");
        }
        return d.intValue();
    }

    public static Long id(Map<String, Object> b, String key, String label) {
        Double d = number(b, key, label);
        if (d == null) {
            throw bad(label + " is required");
        }
        return d.longValue();
    }

    public static boolean bool(Map<String, Object> b, String key) {
        Object v = b.get(key);
        if (v instanceof Boolean) {
            return (Boolean) v;
        }
        return v != null && "true".equalsIgnoreCase(String.valueOf(v).trim());
    }

    public static void checkPassword(String password) {
        if (password == null || password.length() < 6) {
            throw bad("Password must be at least 6 characters");
        }
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw bad("Password is too long");
        }
    }
}
