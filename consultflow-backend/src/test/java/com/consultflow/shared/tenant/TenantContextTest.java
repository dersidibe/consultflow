package com.consultflow.shared.tenant;

import com.consultflow.shared.domain.valueobject.TenantId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class TenantContextTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldSetAndGetTenantId() {
        TenantId tenantId = TenantId.of(UUID.randomUUID());

        TenantContext.setTenantId(tenantId);

        assertThat(TenantContext.getTenantId()).isEqualTo(tenantId);
    }

    @Test
    void shouldThrowExceptionWhenGettingUninitializedTenantId() {
        assertThatThrownBy(TenantContext::getTenantId)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Tenant context not initialized");
    }

    @Test
    void shouldReturnNullWhenTenantIdNotSet() {
        assertThat(TenantContext.getTenantIdOrNull()).isNull();
    }

    @Test
    void shouldSetAndGetPlatformAdmin() {
        TenantContext.setPlatformAdmin(true);

        assertThat(TenantContext.isPlatformAdmin()).isTrue();
    }

    @Test
    void shouldDefaultToFalseForPlatformAdmin() {
        assertThat(TenantContext.isPlatformAdmin()).isFalse();
    }

    @Test
    void shouldClearContext() {
        TenantId tenantId = TenantId.of(UUID.randomUUID());
        TenantContext.setTenantId(tenantId);
        TenantContext.setPlatformAdmin(true);

        TenantContext.clear();

        assertThat(TenantContext.getTenantIdOrNull()).isNull();
        assertThat(TenantContext.isPlatformAdmin()).isFalse();
    }

    @Test
    void shouldAllowMultipleSetAndClearCycles() {
        TenantId tenantId1 = TenantId.of(UUID.randomUUID());
        TenantId tenantId2 = TenantId.of(UUID.randomUUID());

        TenantContext.setTenantId(tenantId1);
        assertThat(TenantContext.getTenantId()).isEqualTo(tenantId1);

        TenantContext.clear();
        assertThat(TenantContext.getTenantIdOrNull()).isNull();

        TenantContext.setTenantId(tenantId2);
        assertThat(TenantContext.getTenantId()).isEqualTo(tenantId2);

        TenantContext.clear();
    }
}