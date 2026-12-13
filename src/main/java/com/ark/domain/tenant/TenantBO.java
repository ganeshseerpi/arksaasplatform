package com.ark.domain.tenant;

import java.time.Instant;

/**
 * A tenant as the business sees it. {@code id}, {@code createdTime} and {@code updatedTime} are null
 * until it is saved; the database layer sets the times.
 */
public record TenantBO(Long id, String name, Instant createdTime, Instant updatedTime) {

    public static TenantBO newTenant(String name) {
        return new TenantBO(null, name, null, null);
    }

    public TenantBO withName(String newName) {
        return new TenantBO(id, newName, createdTime, updatedTime);
    }
}
