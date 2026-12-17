package com.msa.common.event.live;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class LiveEventTest {

    private static final UUID LIVE_UUID = UUID.fromString("0193c4d5-1111-7000-8000-000000000001");
    private static final UUID SHOP_UUID = UUID.fromString("0193b0c1-3333-7000-8000-000000000003");
    private static final UUID SELLER_UUID = UUID.fromString("0193b0c1-4444-7000-8000-000000000004");
    private static final UUID COUPON_UUID = UUID.fromString("0193b0c1-5555-7000-8000-000000000005");
    private static final UUID SESSION_UUID = UUID.fromString("0193c4d5-8888-7000-8000-000000000008");
    private static final UUID USER_UUID = UUID.fromString("0193c4d5-9999-7000-8000-000000000009");
    private static final String DEVICE_ID = "device-1";
    private static final LocalDateTime START = LocalDateTime.parse("2026-12-03T19:00:00");
    private static final LocalDateTime END = LocalDateTime.parse("2026-12-03T20:00:00");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-03T10:00:00Z");
    private static final List<LiveProduct> PRODUCTS = List.of(new LiveProduct(
            UUID.fromString("0193b0c1-6666-7000-8000-000000000006"),
            UUID.fromString("0193b0c1-7777-7000-8000-000000000007")));

    static Stream<LiveEvent> events() {
        return Stream.of(
                new LiveCreatedEvent(LIVE_UUID, SHOP_UUID, SELLER_UUID, "라이브", null, null, "FASHION",
                        START, END, List.of("겨울"), PRODUCTS, List.of(COUPON_UUID), List.of()),
                new LiveUpdatedEvent(LIVE_UUID, SHOP_UUID, "라이브", "설명", "https://img", "BEAUTY",
                        START, END, List.of(), PRODUCTS, List.of(), true, START),
                new LiveStartScheduledEvent(LIVE_UUID, SHOP_UUID, SELLER_UUID, "라이브", START, START.plusMinutes(10)),
                new LiveStartedEvent(LIVE_UUID, SHOP_UUID, "쇼핑몰", "라이브", "https://img", "https://play", START, END),
                new LiveCanceledEvent(LIVE_UUID, SHOP_UUID, "라이브", START, LiveCancelReason.SELLER_CANCELED),
                new LiveEndedEvent(LIVE_UUID, SHOP_UUID, START, END, LiveEndReason.TIME_LIMIT),
                new LiveCouponUnlockedEvent(LIVE_UUID, SHOP_UUID, COUPON_UUID, 100, 120, START),
                new LiveEnteredEvent(LIVE_UUID, SESSION_UUID, USER_UUID, DEVICE_ID),
                new LiveLeftEvent(LIVE_UUID, SESSION_UUID, USER_UUID, DEVICE_ID, "USER_EXIT")
        );
    }

    @ParameterizedTest
    @MethodSource("events")
    <T extends LiveEvent> void 라이브_이벤트는_LIVE_와_liveUuid_로_발행된다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload);

        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.LIVE);
        assertThat(envelope.aggregateUuid()).isEqualTo(LIVE_UUID.toString());
    }

    @ParameterizedTest
    @MethodSource("events")
    void eventType_은_클래스명에서_Event_를_뺀_이름이다(LiveEvent payload) {
        String className = payload.getClass().getSimpleName();

        assertThat(payload.eventType()).isEqualTo(className.substring(0, className.length() - "Event".length()));
    }

    @ParameterizedTest
    @MethodSource("events")
    @SuppressWarnings("unchecked")
    <T extends LiveEvent> void toJson_후_fromJson_하면_값이_같다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload, OCCURRED_AT);

        EventEnvelope<T> result = EventJson.fromJson(EventJson.toJson(envelope), (Class<T>) payload.getClass());

        assertThat(result).isEqualTo(envelope);
    }

    @Test
    void UUID_와_LocalDateTime_은_문자열로_나온다() {
        LiveStartedEvent payload = new LiveStartedEvent(
                LIVE_UUID, SHOP_UUID, "쇼핑몰", "라이브", null, null, START, END);

        JsonNode node = JsonMapper.builder().build()
                .readTree(EventJson.toJson(EventEnvelope.of(payload))).get("payload");

        assertThat(node.get("liveUuid").asString()).isEqualTo(LIVE_UUID.toString());
        assertThat(node.get("actualStartAt").asString()).isEqualTo("2026-12-03T19:00:00");
    }

    @Test
    void LiveEntered_와_LiveLeft_는_확정된_페이로드_키로_나간다() {
        JsonMapper mapper = JsonMapper.builder().build();

        JsonNode entered = mapper.readTree(EventJson.toJson(EventEnvelope.of(
                new LiveEnteredEvent(LIVE_UUID, SESSION_UUID, USER_UUID, DEVICE_ID)))).get("payload");
        JsonNode left = mapper.readTree(EventJson.toJson(EventEnvelope.of(
                new LiveLeftEvent(LIVE_UUID, SESSION_UUID, USER_UUID, DEVICE_ID, "USER_EXIT")))).get("payload");

        assertThat(entered.propertyNames()).containsExactlyInAnyOrder("liveId", "sessionId", "userId", "deviceId");
        assertThat(left.propertyNames()).containsExactlyInAnyOrder("liveId", "sessionId", "userId", "deviceId", "reason");
        assertThat(left.get("reason").asString()).isEqualTo("USER_EXIT");
    }
}
