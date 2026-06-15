package com.gsips.gsips_api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a business rule is violated (bad input, invalid state transition).
 * Maps to HTTP 400 Bad Request.
 * Replaces all IllegalArgumentException / IllegalStateException throws in services.
 * Examples:
 *   - SIP day not in range 1-28
 *   - Pause an already-paused SIP
 *   - Allocation % exceeds 100
 *   - Wrong fund type value
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
