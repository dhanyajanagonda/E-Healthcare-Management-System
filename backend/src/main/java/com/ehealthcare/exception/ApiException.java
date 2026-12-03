package com.ehealthcare.exception;

import org.springframework.http.HttpStatus;

/** An error we expect (wrong password, email already used...). Becomes a JSON { "message": "..." } response. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
