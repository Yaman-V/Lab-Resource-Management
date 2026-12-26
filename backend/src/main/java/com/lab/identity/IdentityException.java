package com.lab.identity;

import org.springframework.http.HttpStatus;

public class IdentityException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final HttpStatus status;
    private final String code;

    private IdentityException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    static IdentityException badRequest(String code, String message) {
        return new IdentityException(HttpStatus.BAD_REQUEST, code, message);
    }

    static IdentityException unauthorized(String code, String message) {
        return new IdentityException(HttpStatus.UNAUTHORIZED, code, message);
    }

    static IdentityException notFound(String code, String message) {
        return new IdentityException(HttpStatus.NOT_FOUND, code, message);
    }

    static IdentityException conflict(String code, String message) {
        return new IdentityException(HttpStatus.CONFLICT, code, message);
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
}
