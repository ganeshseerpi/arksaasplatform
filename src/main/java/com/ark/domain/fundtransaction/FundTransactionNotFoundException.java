package com.ark.domain.fundtransaction;

import com.ark.domain.common.NotFoundException;

public class FundTransactionNotFoundException extends NotFoundException {

    public FundTransactionNotFoundException(Long id) {
        super("Fund transaction " + id + " not found");
    }
}
