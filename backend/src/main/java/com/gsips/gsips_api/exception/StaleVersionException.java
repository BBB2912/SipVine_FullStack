package com.gsips.gsips_api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when an optimistic lock check fails (rowVersion mismatch).
 * Maps to HTTP 409 Conflict.
 * Checked after every @Modifying query that returns int — if result == 0, throw this.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class StaleVersionException extends RuntimeException {

    public StaleVersionException(String resourceName) {
        super(resourceName + " was modified by another request. Please refresh and retry.");
    }
}
