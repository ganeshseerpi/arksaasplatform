package com.ark.domain.common;

/** Something the caller referred to doesn't exist (or is soft-deleted). The API returns 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
