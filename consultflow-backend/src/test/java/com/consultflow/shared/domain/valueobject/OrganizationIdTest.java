package com.consultflow.shared.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class OrganizationIdTest {

    @Test
    void shouldCreateOrganizationIdFromValidUuid() {
        UUID uuid = UUID.randomUUID();
        OrganizationId organizationId = OrganizationId.of(uuid);

        assertThat(organizationId.value()).isEqualTo(uuid);
    }

    @Test
    void shouldThrowExceptionWhenCreatingWithNull() {
        assertThatThrownBy(() -> OrganizationId.of(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("OrganizationId value cannot be null");
    }

    @Test
    void shouldGenerateNewOrganizationId() {
        OrganizationId organizationId = OrganizationId.generate();

        assertThat(organizationId.value()).isNotNull();
    }

    @Test
    void shouldCreateFromString() {
        UUID uuid = UUID.randomUUID();
        OrganizationId organizationId = OrganizationId.fromString(uuid.toString());

        assertThat(organizationId.value()).isEqualTo(uuid);
    }

    @Test
    void shouldHaveCorrectToString() {
        UUID uuid = UUID.randomUUID();
        OrganizationId organizationId = OrganizationId.of(uuid);

        assertThat(organizationId.toString()).isEqualTo(uuid.toString());
    }

    @Test
    void shouldBeEqualWhenValuesAreEqual() {
        UUID uuid = UUID.randomUUID();
        OrganizationId id1 = OrganizationId.of(uuid);
        OrganizationId id2 = OrganizationId.of(uuid);

        assertThat(id1).isEqualTo(id2);
        assertThat(id1.hashCode()).isEqualTo(id2.hashCode());
    }
}