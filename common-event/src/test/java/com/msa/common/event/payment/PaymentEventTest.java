package com.msa.common.event.payment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;

class PaymentEventTest {

    private static final String PAYMENT_UUID = "0193d101-0000-7000-8000-00000000b001";
    private static final String ORDER_UUID = "0193d001-0000-7000-8000-00000000a001";
    private static final Instant NOW = Instant.parse("2026-12-07T05:15:00Z");

    static Stream<PaymentEvent> events() {
        return Stream.of(
                new PaymentApprovedEvent(PAYMENT_UUID, ORDER_UUID, 22_000L, "카드", NOW),
                new PaymentFailedEvent(PAYMENT_UUID, ORDER_UUID, "REJECT_CARD_PAYMENT", null, NOW),
                new PaymentCanceledEvent(PAYMENT_UUID, ORDER_UUID, null, "FULL", List.of(), 0L, "EXPIRED", NOW),
                new PaymentCancelFailedEvent(PAYMENT_UUID, ORDER_UUID, "cancel-1", "PAYMENT_ALREADY_CLOSED", null, NOW)
        );
    }

    @ParameterizedTest
    @MethodSource("events")
    <T extends PaymentEvent> void 결제_이벤트는_PAYMENT_와_paymentUuid_로_발행된다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload);

        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.PAYMENT);
        assertThat(envelope.aggregateUuid()).isEqualTo(PAYMENT_UUID);
    }

    @ParameterizedTest
    @MethodSource("events")
    void eventType_은_클래스명에서_Event_를_뺀_이름이다(PaymentEvent payload) {
        String className = payload.getClass().getSimpleName();

        assertThat(payload.eventType()).isEqualTo(className.substring(0, className.length() - "Event".length()));
    }

    @ParameterizedTest
    @MethodSource("events")
    @SuppressWarnings("unchecked")
    <T extends PaymentEvent> void toJson_후_fromJson_하면_값이_같다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload, NOW);

        EventEnvelope<T> result = EventJson.fromJson(EventJson.toJson(envelope), (Class<T>) payload.getClass());

        assertThat(result).isEqualTo(envelope);
    }
}
