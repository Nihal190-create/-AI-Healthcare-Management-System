package com.healthcare.healthcaremanagement.exception;

/**
 * Sealed hierarchy for AI screening failures.
 * Each subtype maps to exactly one {@link com.healthcare.healthcaremanagement.entity.enums.AiStatus}
 * in {@code AiScreeningService} (Phase 9B).
 */
public abstract sealed class AiServiceException extends RuntimeException
        permits AiServiceException.Unavailable,
                AiServiceException.Auth,
                AiServiceException.BadRequest,
                AiServiceException.Internal,
                AiServiceException.InvalidResponse {

    protected AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    /** AI service unreachable (connection refused, DNS, connect timeout, read timeout). */
    public static final class Unavailable extends AiServiceException {
        public Unavailable(String message, Throwable cause) { super(message, cause); }
    }

    /** AI service rejected our API key (HTTP 401). */
    public static final class Auth extends AiServiceException {
        public Auth(String message, Throwable cause) { super(message, cause); }
    }

    /** AI service rejected the image (HTTP 400). */
    public static final class BadRequest extends AiServiceException {
        public BadRequest(String message, Throwable cause) { super(message, cause); }
    }

    /** AI service returned a server error (HTTP 5xx). */
    public static final class Internal extends AiServiceException {
        public Internal(String message, Throwable cause) { super(message, cause); }
    }

    /** AI service returned 200 but the body was malformed or incomplete. */
    public static final class InvalidResponse extends AiServiceException {
        public InvalidResponse(String message, Throwable cause) { super(message, cause); }
    }
}