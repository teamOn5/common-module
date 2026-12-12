package com.msa.common.event.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;

class AuthEventTest {

    private static final String ACCOUNT_UUID = "0193d201-0000-7000-8000-00000000c001";
    private static final Instant NOW = Instant.parse("2026-12-12T05:15:00Z");

    static Stream<AuthEvent> events() {
        return Stream.of(
                new AccountWithdrawnEvent(ACCOUNT_UUID, NOW)
        );
    }

    @ParameterizedTest
    @MethodSource("events")
    <T extends AuthEvent> void 인증_이벤트는_USER_와_accountUuid_로_발행된다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload);

        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.USER);
        assertThat(envelope.aggregateUuid()).isEqualTo(ACCOUNT_UUID);
    }

    @ParameterizedTest
    @MethodSource("events")
    void eventType_은_클래스명에서_Event_를_뺀_이름이다(AuthEvent payload) {
        String className = payload.getClass().getSimpleName();

        assertThat(payload.eventType()).isEqualTo(className.substring(0, className.length() - "Event".length()));
    }

    @ParameterizedTest
    @MethodSource("events")
    @SuppressWarnings("unchecked")
    <T extends AuthEvent> void toJson_후_fromJson_하면_값이_같다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload, NOW);

        EventEnvelope<T> result = EventJson.fromJson(EventJson.toJson(envelope), (Class<T>) payload.getClass());

        assertThat(result).isEqualTo(envelope);
    }
}
