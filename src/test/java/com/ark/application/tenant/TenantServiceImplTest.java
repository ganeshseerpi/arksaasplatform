package com.ark.application.tenant;

import com.ark.domain.common.PageBO;
import com.ark.domain.common.PageRequestBO;
import com.ark.domain.tenant.DuplicateTenantException;
import com.ark.domain.tenant.TenantBO;
import com.ark.domain.tenant.TenantNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Business rules only: runs without Docker, HTTP or Micronaut. */
class TenantServiceImplTest {

    private InMemoryTenantPersistenceAdapter persistence;
    private TenantService service;

    @BeforeEach
    void setUp() {
        persistence = new InMemoryTenantPersistenceAdapter();
        service = new TenantServiceImpl(persistence);
    }

    @Test
    void createAssignsIdAndTrimsName() {
        TenantBO created = service.create("  acme  ");

        assertNotNull(created.id());
        assertEquals("acme", created.name());
    }

    @Test
    void createRejectsDuplicateName() {
        service.create("acme");

        assertThrows(DuplicateTenantException.class, () -> service.create("acme"));
    }

    @Test
    void namesAreCaseSensitive() {
        service.create("acme");

        TenantBO other = service.create("Acme");

        assertEquals("Acme", other.name());
    }

    @Test
    void getThrowsWhenMissing() {
        assertThrows(TenantNotFoundException.class, () -> service.get(99L));
    }

    @Test
    void renameChangesName() {
        TenantBO created = service.create("acme");

        TenantBO renamed = service.rename(created.id(), "globex");

        assertEquals("globex", renamed.name());
        assertEquals(created.createdTime(), renamed.createdTime());
        assertFalse(renamed.updatedTime().isBefore(created.updatedTime()));
        assertEquals("globex", service.get(created.id()).name());
    }

    @Test
    void renameToOwnNameIsAllowed() {
        TenantBO created = service.create("acme");

        assertEquals("acme", service.rename(created.id(), "acme").name());
    }

    @Test
    void renameRejectsNameOfAnotherTenant() {
        service.create("acme");
        TenantBO globex = service.create("globex");

        assertThrows(DuplicateTenantException.class, () -> service.rename(globex.id(), "acme"));
    }

    @Test
    void renameThrowsWhenMissing() {
        assertThrows(TenantNotFoundException.class, () -> service.rename(99L, "acme"));
    }

    @Test
    void deleteRemovesTenant() {
        TenantBO created = service.create("acme");

        service.delete(created.id());

        assertFalse(persistence.existsById(created.id()));
    }

    @Test
    void deleteThrowsWhenMissing() {
        assertThrows(TenantNotFoundException.class, () -> service.delete(99L));
    }

    @Test
    void searchDelegatesFilterAndPaging() {
        service.create("acme");
        service.create("acme-west");
        service.create("globex");

        PageBO<TenantBO> page = service.search("ACM", new PageRequestBO(0, 1));

        assertEquals(1, page.items().size());
        assertEquals("acme", page.items().getFirst().name());
        assertEquals(2, page.totalItems());
        assertEquals(2, page.totalPages());
    }
}
