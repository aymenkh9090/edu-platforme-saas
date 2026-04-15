package com.school.tenant.context;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TenantContextTest {

    @Test
    void shouldStoreAndClearTenantScopedValues() {
        TenantContext.setCurrentTenant("etab-01");
        TenantContext.setUserId(42L);
        TenantContext.setUserRole("ADMIN_ETAB");

        assertEquals("etab-01", TenantContext.getCurrentTenant());
        assertEquals(42L, TenantContext.getUserId());
        assertEquals("ADMIN_ETAB", TenantContext.getUserRole());

        TenantContext.clear();

        assertNull(TenantContext.getCurrentTenant());
        assertNull(TenantContext.getUserId());
        assertNull(TenantContext.getUserRole());
    }
}
