package com.ark.domain.tenant;

public class TenantNotFoundException extends RuntimeException {

    public TenantNotFoundException(Long id) {
        super("Tenant " + id + " not found");
    }
}
