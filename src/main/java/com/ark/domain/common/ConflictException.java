package com.ark.domain.common;

/** The request is valid but clashes with the current state (duplicate, in use, inactive). API: 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
