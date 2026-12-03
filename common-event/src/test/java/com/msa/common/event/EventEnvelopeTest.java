package com.msa.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.event.example.ExampleCreatedEvent;
import com.msa.common.event.example.ExampleEventType;

class EventEnvelopeTest {

    private static final String EXAMPLE_UUID = "0193c4d5-1111-7000-8000-000000000001";
    private static final Instant NOW = Instant.parse("2026-11-30T10:15:30Z");

    private final ExampleCreatedEvent payload = new ExampleCreatedEvent(
            EXAMPLE_UUID, "0193b0c1-3333-7000-8000-000000000003", "예시", 10_000L, "READY", NOW);

    @Test
    void of_는_payload_에서_envelope_값을_채운다() {
        EventEnvelope<ExampleCreatedEvent> envelope = EventEnvelope.of(payload);

        assertThat(UUID.fromString(envelope.eventId()).toString()).isEqualTo(envelope.eventId());
        assertThat(envelope.eventType()).isEqualTo(ExampleEventType.CREATED);
        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.EXAMPLE);
        assertThat(envelope.aggregateUuid()).isEqualTo(EXAMPLE_UUID);
        assertThat(envelope.occurredAt()).isNotNull();
        assertThat(envelope.payload()).isSameAs(payload);
    }

    @Test
    void of_는_호출마다_다른_eventId_를_만든다() {
        assertThat(EventEnvelope.of(payload).eventId()).isNotEqualTo(EventEnvelope.of(payload).eventId());
    }

    @Test
    void kafkaKey_는_aggregateUuid_다() {
        EventEnvelope<ExampleCreatedEvent> envelope = EventEnvelope.of(payload);

        assertThat(envelope.kafkaKey()).isEqualTo(envelope.aggregateUuid());
    }

    @Test
    void occurredAt_을_지정할_수_있다() {
        assertThat(EventEnvelope.of(payload, NOW).occurredAt()).isEqualTo(NOW);
    }

    @Test
    void payload_가_null_이면_예외() {
        assertInvalidInput(() -> EventEnvelope.of(null));
    }

    @Test
    void occurredAt_이_null_이면_예외() {
        assertInvalidInput(() -> EventEnvelope.of(payload, null));
    }

    @Test
    void aggregateUuid_가_null_이면_예외() {
        assertInvalidInput(() -> EventEnvelope.of(new ExampleCreatedEvent(null, "shop", "예시", 10_000L, "READY", NOW)));
    }

    @Test
    void 필수_값이_null_이면_예외() {
        assertInvalidInput(() -> new EventEnvelope<>(null, ExampleEventType.CREATED, AggregateType.EXAMPLE, EXAMPLE_UUID, NOW, payload));
        assertInvalidInput(() -> new EventEnvelope<>("id", null, AggregateType.EXAMPLE, EXAMPLE_UUID, NOW, payload));
        assertInvalidInput(() -> new EventEnvelope<>("id", ExampleEventType.CREATED, null, EXAMPLE_UUID, NOW, payload));
    }

    @Test
    void eventType_이_payload_와_다르면_예외() {
        assertInvalidInput(() -> new EventEnvelope<>("id", "Other", AggregateType.EXAMPLE, EXAMPLE_UUID, NOW, payload));
    }

    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(CommonErrorCode.INVALID_INPUT);
    }
}
