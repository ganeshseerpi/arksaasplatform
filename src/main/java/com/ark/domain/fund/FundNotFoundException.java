package com.ark.domain.fund;

import com.ark.domain.common.NotFoundException;

public class FundNotFoundException extends NotFoundException {

    public FundNotFoundException(Long id) {
        super("Fund " + id + " not found");
    }
}
