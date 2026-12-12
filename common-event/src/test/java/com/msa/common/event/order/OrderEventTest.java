package com.msa.common.event.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;

class OrderEventTest {

    private static final String ORDER_UUID = "0193c4d5-aaaa-7000-8000-000000000001";
    private static final String ACCOUNT_UUID = "0193b0c1-8888-7000-8000-000000000008";
    private static final String SHOP_UUID = "0193b0c1-3333-7000-8000-000000000003";
    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private static final List<OrderItemLine> ITEMS = List.of(new OrderItemLine(
            "item-1", SHOP_UUID, "product-1", "option-1", 2, 10_000L, 20_000L, 1_000L, "LIVE", "live-1", null));
    private static final List<AppliedCoupon> COUPONS = List.of(
            new AppliedCoupon("issued-1", "coupon-1", SHOP_UUID, 1_000L));

    static Stream<OrderEvent> events() {
        return Stream.of(
                new OrderCreatedEvent(ORDER_UUID, "20261203-0001", ACCOUNT_UUID, "CART", "상품 외 1건",
                        20_000L, 1_000L, 3_000L, 22_000L, ITEMS, COUPONS, NOW),
                new OrderPaidEvent(ORDER_UUID, "20261203-0001", ACCOUNT_UUID, "payment-1", 22_000L, ITEMS, COUPONS, NOW),
                new OrderCancelRequestedEvent(ORDER_UUID, "cancel-1", ACCOUNT_UUID, "FULL", List.of("item-1"),
                        22_000L, "USER", "CHANGE_OF_MIND", null, NOW),
                new OrderCanceledEvent(ORDER_UUID, "20261203-0001", ACCOUNT_UUID, "FULL", true, ITEMS, COUPONS,
                        22_000L, "CHANGE_OF_MIND", "cancel-1", NOW),
                new OrderDeliveryUpdatedEvent(ORDER_UUID, "order-shop-1", SHOP_UUID, ACCOUNT_UUID, "SHIPPING",
                        "CJ", "1234567890", List.of("item-1"), NOW),
                new OrderCompletedEvent(ORDER_UUID, "20261203-0001", ACCOUNT_UUID, "BUYER", ITEMS, NOW)
        );
    }

    @ParameterizedTest
    @MethodSource("events")
    <T extends OrderEvent> void 주문_이벤트는_ORDER_와_orderUuid_로_발행된다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload);

        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.ORDER);
        assertThat(envelope.aggregateUuid()).isEqualTo(ORDER_UUID);
    }

    @ParameterizedTest
    @MethodSource("events")
    void eventType_은_클래스명에서_Event_를_뺀_이름이다(OrderEvent payload) {
        String className = payload.getClass().getSimpleName();

        assertThat(payload.eventType()).isEqualTo(className.substring(0, className.length() - "Event".length()));
    }

    @ParameterizedTest
    @MethodSource("events")
    @SuppressWarnings("unchecked")
    <T extends OrderEvent> void toJson_후_fromJson_하면_값이_같다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload, NOW);

        EventEnvelope<T> result = EventJson.fromJson(EventJson.toJson(envelope), (Class<T>) payload.getClass());

        assertThat(result).isEqualTo(envelope);
    }
}
