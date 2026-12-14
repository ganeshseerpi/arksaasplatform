package com.ark.domain.investor;

import com.ark.domain.common.ConflictException;

public class DuplicateInvestorException extends ConflictException {

    public DuplicateInvestorException(String email) {
        super("An investor with email '" + email + "' already exists");
    }
}
