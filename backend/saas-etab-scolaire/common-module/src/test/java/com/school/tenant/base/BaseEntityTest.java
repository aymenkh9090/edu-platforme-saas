package com.school.tenant.base;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BaseEntityTest {

    @Test
    void prePersistShouldInitializeAuditTimestamps() {
        TestEntity entity = new TestEntity();

        entity.prePersist();

        assertNotNull(entity.getCreatedAt());
        assertNotNull(entity.getUpdatedAt());
        assertEquals(entity.getCreatedAt(), entity.getUpdatedAt());
    }

    @Test
    void preUpdateShouldRefreshUpdatedAtOnly() throws InterruptedException {
        TestEntity entity = new TestEntity();
        entity.prePersist();
        LocalDateTime createdAt = entity.getCreatedAt();

        Thread.sleep(5);
        entity.preUpdate();

        assertEquals(createdAt, entity.getCreatedAt());
        assertTrue(entity.getUpdatedAt().isAfter(createdAt));
    }

    private static final class TestEntity extends BaseEntity {
    }
}
