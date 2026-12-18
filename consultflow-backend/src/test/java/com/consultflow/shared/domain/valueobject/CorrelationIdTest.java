package com.consultflow.shared.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class CorrelationIdTest {

    @Test
    void shouldCreateCorrelationIdFromValidString() {
        String correlationId = "test-correlation-id";
        CorrelationId id = CorrelationId.of(correlationId);

        assertThat(id.value()).isEqualTo(correlationId);
    }

    @Test
    void shouldThrowExceptionWhenCreatingWithNull() {
        assertThatThrownBy(() -> CorrelationId.of(null))
            .isInstanceOf(NullPointerException.class)
            .hasMessageContaining("CorrelationId value cannot be null");
    }

    @Test
    void voidThrowExceptionWhenCreatingWithBlank() {
        assertThatThrownBy(() -> CorrelationId.of(""))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("CorrelationId value cannot be blank");
    }

    @Test
    void shouldGenerateNewCorrelationId() {
        CorrelationId id = CorrelationId.generate();

        assertThat(id.value()).isNotNull();
        assertThat(id.value()).matches("[0-9a-fA-F-]{36}");
    }

    @Test
    void shouldHaveCorrectToString() {
        String correlationId = "test-correlation-id";
        CorrelationId id = CorrelationId.of(correlationId);

        assertThat(id.toString()).isEqualTo(correlationId);
    }

    @Test
    void shouldBeEqualWhenValuesAreEqual() {
        CorrelationId id1 = CorrelationId.of("test-id");
        CorrelationId id2 = CorrelationId.of("test-id");

        assertThat(id1).isEqualTo(id2);
        assertThat(id1.hashCode()).isEqualTo(id2.hashCode());
    }
}