package com.msa.common.event.coupon;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;

class CouponEventTest {

    private static final UUID SHOP_COUPON_UUID = UUID.fromString("0193c4d5-2222-7000-8000-000000000002");
    private static final UUID COUPON_UUID = UUID.fromString("0193c4d5-5555-7000-8000-000000000005");
    private static final UUID SHOP_UUID = UUID.fromString("0193b0c1-3333-7000-8000-000000000003");
    private static final UUID USER_UUID = UUID.fromString("0193b0c1-8888-7000-8000-000000000008");
    private static final UUID USER_COUPON_UUID = UUID.fromString("0193b0c1-9999-7000-8000-000000000009");
    private static final UUID ORDER_UUID = UUID.fromString("0193b0c1-7777-7000-8000-000000000007");
    private static final LocalDateTime START = LocalDateTime.parse("2026-12-03T00:00:00");
    private static final LocalDateTime END = LocalDateTime.parse("2026-12-31T23:59:59");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-03T10:00:00Z");

    static Stream<CouponEvent> events() {
        return Stream.of(
                new CouponUpdatedEvent(SHOP_COUPON_UUID, COUPON_UUID, SHOP_UUID, "겨울 쿠폰", null,
                        100, 1, START, END, START),
                new CouponDeactivatedEvent(SHOP_COUPON_UUID, COUPON_UUID, SHOP_UUID,
                        CouponType.LIVE, CouponDeactivateReason.EXPIRED),
                new CouponExpiringEvent(USER_COUPON_UUID, SHOP_COUPON_UUID, COUPON_UUID, SHOP_UUID, USER_UUID,
                        "겨울 쿠폰", 30_000L, END)
        );
    }

    @ParameterizedTest
    @MethodSource("events")
    <T extends CouponEvent> void 쿠폰_이벤트는_COUPON_과_shopCouponUuid_로_발행된다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload);

        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.COUPON);
        assertThat(envelope.aggregateUuid()).isEqualTo(SHOP_COUPON_UUID.toString());
    }

    @ParameterizedTest
    @MethodSource("events")
    void eventType_은_클래스명에서_Event_를_뺀_이름이다(CouponEvent payload) {
        String className = payload.getClass().getSimpleName();

        assertThat(payload.eventType()).isEqualTo(className.substring(0, className.length() - "Event".length()));
    }

    @ParameterizedTest
    @MethodSource("events")
    @SuppressWarnings("unchecked")
    <T extends CouponEvent> void toJson_후_fromJson_하면_값이_같다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload, OCCURRED_AT);

        EventEnvelope<T> result = EventJson.fromJson(EventJson.toJson(envelope), (Class<T>) payload.getClass());

        assertThat(result).isEqualTo(envelope);
    }

    @Test
    void 쿠폰_예약_취소_이벤트는_userCouponUuid_로_발행되고_왕복된다() {
        CouponReservationCanceledEvent payload = new CouponReservationCanceledEvent(
                ORDER_UUID, USER_COUPON_UUID, SHOP_UUID, "결제 실패", OCCURRED_AT);
        EventEnvelope<CouponReservationCanceledEvent> envelope = EventEnvelope.of(payload, OCCURRED_AT);

        assertThat(envelope.eventType()).isEqualTo("CouponReservationCanceled");
        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.COUPON);
        assertThat(envelope.aggregateUuid()).isEqualTo(USER_COUPON_UUID.toString());
        assertThat(EventJson.fromJson(EventJson.toJson(envelope), CouponReservationCanceledEvent.class))
                .isEqualTo(envelope);
    }

    @Test
    void totalQuantity_가_null_이면_무제한으로_왕복된다() {
        EventEnvelope<CouponUpdatedEvent> envelope = EventEnvelope.of(new CouponUpdatedEvent(
                SHOP_COUPON_UUID, COUPON_UUID, SHOP_UUID, "쿠폰", null, null, 1, START, END, START));

        CouponUpdatedEvent result = EventJson.fromJson(EventJson.toJson(envelope), CouponUpdatedEvent.class).payload();

        assertThat(result.totalQuantity()).isNull();
    }
}
