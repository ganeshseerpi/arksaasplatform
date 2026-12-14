package com.ark.domain.fund;

import com.ark.domain.common.ConflictException;

public class DuplicateFundException extends ConflictException {

    public DuplicateFundException(String name) {
        super("Fund '" + name + "' already exists");
    }
}
