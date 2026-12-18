package com.consultflow.shared.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class TenantIdTest {

    @Test
    void shouldCreateTenantIdFromValidUuid() {
        UUID uuid = UUID.randomUUID();
        TenantId tenantId = TenantId.of(uuid);

        assertThat(tenantId.value()).isEqualTo(uuid);
    }

    @Test
    void shouldThrowExceptionWhenCreatingWithNull() {
        assertThatThrownBy(() -> TenantId.of(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("TenantId value cannot be null");
    }

    @Test
    void shouldGenerateNewTenantId() {
        TenantId tenantId = TenantId.generate();

        assertThat(tenantId.value()).isNotNull();
    }

    @Test
    void shouldHaveCorrectToString() {
        UUID uuid = UUID.randomUUID();
        TenantId tenantId = TenantId.of(uuid);

        assertThat(tenantId.toString()).isEqualTo(uuid.toString());
    }

    @Test
    void shouldBeEqualWhenValuesAreEqual() {
        UUID uuid = UUID.randomUUID();
        TenantId tenantId1 = TenantId.of(uuid);
        TenantId tenantId2 = TenantId.of(uuid);

        assertThat(tenantId1).isEqualTo(tenantId2);
        assertThat(tenantId1.hashCode()).isEqualTo(tenantId2.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValuesDiffer() {
        TenantId tenantId1 = TenantId.of(UUID.randomUUID());
        TenantId tenantId2 = TenantId.of(UUID.randomUUID());

        assertThat(tenantId1).isNotEqualTo(tenantId2);
    }
}