package com.msa.common.event.shop;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;

class ShopEventTest {

    private static final UUID SHOP_UUID = UUID.fromString("0193b0c1-3333-7000-8000-000000000003");
    private static final UUID OWNER_UUID = UUID.fromString("0193b0c1-4444-7000-8000-000000000004");
    private static final UUID USER_UUID = UUID.fromString("0193b0c1-8888-7000-8000-000000000008");
    private static final LocalDateTime NOW = LocalDateTime.parse("2026-12-03T19:00:00");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-03T10:00:00Z");

    static Stream<ShopEvent> events() {
        return Stream.of(
                new ShopCreatedEvent(SHOP_UUID, OWNER_UUID, "쇼핑몰", ShopStatus.PENDING, NOW),
                new ShopUpdatedEvent(SHOP_UUID, "쇼핑몰", "소개", "https://logo", null, NOW),
                new ShopStatusChangedEvent(SHOP_UUID, ShopStatus.PENDING, ShopStatus.ACTIVE, NOW),
                new ShopSubscribedEvent(SHOP_UUID, USER_UUID, NOW),
                new ShopUnsubscribedEvent(SHOP_UUID, USER_UUID, NOW),
                new ShopStaffInvitedEvent(SHOP_UUID, "쇼핑몰", USER_UUID, OWNER_UUID, NOW)
        );
    }

    @ParameterizedTest
    @MethodSource("events")
    <T extends ShopEvent> void 쇼핑몰_이벤트는_SHOP_과_shopUuid_로_발행된다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload);

        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.SHOP);
        assertThat(envelope.aggregateUuid()).isEqualTo(SHOP_UUID.toString());
    }

    @ParameterizedTest
    @MethodSource("events")
    void eventType_은_클래스명에서_Event_를_뺀_이름이다(ShopEvent payload) {
        String className = payload.getClass().getSimpleName();

        assertThat(payload.eventType()).isEqualTo(className.substring(0, className.length() - "Event".length()));
    }

    @ParameterizedTest
    @MethodSource("events")
    @SuppressWarnings("unchecked")
    <T extends ShopEvent> void toJson_후_fromJson_하면_값이_같다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload, OCCURRED_AT);

        EventEnvelope<T> result = EventJson.fromJson(EventJson.toJson(envelope), (Class<T>) payload.getClass());

        assertThat(result).isEqualTo(envelope);
    }
}
