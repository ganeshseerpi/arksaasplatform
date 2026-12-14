package com.ark.domain.investor;

import com.ark.domain.common.NotFoundException;

public class InvestorNotFoundException extends NotFoundException {

    public InvestorNotFoundException(Long id) {
        super("Investor " + id + " not found");
    }
}
