package com.ark.domain.common;

/** Input breaks a business rule that request validation can't express. The API returns 400. */
public class InvalidInputException extends RuntimeException {

    public InvalidInputException(String message) {
        super(message);
    }
}
