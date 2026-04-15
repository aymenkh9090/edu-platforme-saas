package com.school.tenant.base;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BasePkTest {

    @Test
    void shouldExposeFieldsAndEqualityContract() {
        basePk first = new basePk("tenant-1", "2025-2026");
        basePk second = new basePk("tenant-1", "2025-2026");

        assertEquals("tenant-1", first.getTenantId());
        assertEquals("2025-2026", first.getAnneeUniversitaire());
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }
}
