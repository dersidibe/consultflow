package com.consultflow.shared.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class UserIdTest {

    @Test
    void shouldCreateUserIdFromValidUuid() {
        UUID uuid = UUID.randomUUID();
        UserId userId = UserId.of(uuid);

        assertThat(userId.value()).isEqualTo(uuid);
    }

    @Test
    void shouldThrowExceptionWhenCreatingWithNull() {
        assertThatThrownBy(() -> UserId.of(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("UserId value cannot be null");
    }

    @Test
    void shouldGenerateNewUserId() {
        UserId userId = UserId.generate();

        assertThat(userId.value()).isNotNull();
    }

    @Test
    void shouldCreateFromString() {
        UUID uuid = UUID.randomUUID();
        UserId userId = UserId.fromString(uuid.toString());

        assertThat(userId.value()).isEqualTo(uuid);
    }

    @Test
    void shouldThrowExceptionWhenCreatingFromInvalidString() {
        assertThatThrownBy(() -> UserId.fromString("invalid"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldHaveCorrectToString() {
        UUID uuid = UUID.randomUUID();
        UserId userId = UserId.of(uuid);

        assertThat(userId.toString()).isEqualTo(uuid.toString());
    }

    @Test
    void shouldBeEqualWhenValuesAreEqual() {
        UUID uuid = UUID.randomUUID();
        UserId userId1 = UserId.of(uuid);
        UserId userId2 = UserId.of(uuid);

        assertThat(userId1).isEqualTo(userId2);
        assertThat(userId1.hashCode()).isEqualTo(userId2.hashCode());
    }
}