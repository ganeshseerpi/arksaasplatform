package com.ark;

import io.micronaut.runtime.Micronaut;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.tags.Tag;

@OpenAPIDefinition(
        info = @Info(
                title = "arksaasplatform",
                version = "0.1",
                description = "Funds, investors and fund transactions. Errors are RFC 7807 application/problem+json. "
                        + "Lists are paginated (page zero-based, size 1-100) and sorted by createdTime desc unless "
                        + "sort=<field>[,asc|desc] is given. Deletes are soft: the resource returns 404 afterwards."),
        tags = {
                @Tag(name = "Funds", description = "Funds with a base currency and ACTIVE/INACTIVE status"),
                @Tag(name = "Investors", description = "Investors with an optional unique email"),
                @Tag(name = "Fund transactions", description = "Money an investor moves into or out of a fund"),
                @Tag(name = "Reports", description = "Read-only totals and balances by transaction date")
        })
public class Application {

    public static void main(String[] args) {
        Micronaut.run(Application.class, args);
    }
}
