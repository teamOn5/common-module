package com.msa.common.event.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventEnvelope;
import com.msa.common.event.EventJson;

class ProductEventTest {

    private static final UUID PRODUCT_UUID = UUID.fromString("0193b0c1-5555-7000-8000-000000000005");
    private static final UUID SHOP_UUID = UUID.fromString("0193b0c1-3333-7000-8000-000000000003");
    private static final UUID CATEGORY_UUID = UUID.fromString("0193b0c1-6666-7000-8000-000000000006");
    private static final UUID OPTION_UUID = UUID.fromString("0193b0c1-7777-7000-8000-000000000007");
    private static final Instant NOW = Instant.parse("2026-12-07T10:00:00Z");

    static Stream<ProductEvent> events() {
        return Stream.of(
                new ProductCreatedEvent(PRODUCT_UUID, SHOP_UUID, CATEGORY_UUID, "헤드폰", 29_000L, 25_000L,
                        "https://image", "ON_SALE", true),
                new ProductUpdatedEvent(PRODUCT_UUID, List.of(ProductUpdateField.SALE_PRICE),
                        new ProductUpdatedEvent.ProductSnapshot(CATEGORY_UUID, "헤드폰", "설명", 29_000L, 25_000L,
                                "https://image", "ON_SALE", true)),
                new ProductDeletedEvent(PRODUCT_UUID, NOW),
                new ProductSoldOutEvent(PRODUCT_UUID, OPTION_UUID, false)
        );
    }

    @ParameterizedTest
    @MethodSource("events")
    void 상품_이벤트는_PRODUCT_와_productUuid_로_발행된다(ProductEvent payload) {
        EventEnvelope<ProductEvent> envelope = EventEnvelope.of(payload);

        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.PRODUCT);
        assertThat(envelope.aggregateUuid()).isEqualTo(PRODUCT_UUID.toString());
    }

    @ParameterizedTest
    @MethodSource("events")
    void eventType_은_클래스명에서_Event_를_뺀_이름이다(ProductEvent payload) {
        String className = payload.getClass().getSimpleName();

        assertThat(payload.eventType()).isEqualTo(className.substring(0, className.length() - "Event".length()));
    }

    @ParameterizedTest
    @MethodSource("events")
    @SuppressWarnings("unchecked")
    <T extends ProductEvent> void toJson_후_fromJson_하면_값이_같다(T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(payload, NOW);

        EventEnvelope<T> result = EventJson.fromJson(EventJson.toJson(envelope), (Class<T>) payload.getClass());

        assertThat(result).isEqualTo(envelope);
    }

    @Test
    void changedFields_가_비어있으면_예외() {
        assertThatThrownBy(() -> new ProductUpdatedEvent(PRODUCT_UUID, List.of(),
                new ProductUpdatedEvent.ProductSnapshot(CATEGORY_UUID, "헤드폰", "설명", 29_000L, 25_000L,
                        "https://image", "ON_SALE", true)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
