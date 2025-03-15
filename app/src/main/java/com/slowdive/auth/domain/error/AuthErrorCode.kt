package com.slowdive.auth.domain.error

enum class AuthErrorCode(val code: Int) {
    SERVER_UNAVAILABLE(-1),
    CONNECTION_TIMEOUT(-2),
    UNKNOWN_ERROR(-99),
    
    // HTTP Errors
    BAD_REQUEST(400),
    UNAUTHORIZED(401),
    NOT_FOUND(404),
    CONFLICT(409),
    SERVER_ERROR(500),
    
    // Domain-specific errors
    EXISTING_USERNAME_OR_EMAIL(1001),
    BAD_CREDENTIALS(1002),
    INVALID_EMAIL_FORMAT(1003),
    INVALID_PASSWORD_FORMAT(1004),
    INVALID_USERNAME_FORMAT(1005);

    companion object {
        fun fromHttpCode(httpCode: Int): AuthErrorCode {
            return values().find { it.code == httpCode } ?: UNKNOWN_ERROR
        }
    }
} 