package com.ark.domain.tenant;

public class DuplicateTenantException extends RuntimeException {

    public DuplicateTenantException(String name) {
        super("Tenant '" + name + "' already exists");
    }
}
