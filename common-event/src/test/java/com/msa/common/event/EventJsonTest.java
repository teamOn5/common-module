package com.msa.common.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.ErrorCode;
import com.msa.common.event.example.ExampleCreatedEvent;
import com.msa.common.event.example.ExampleEventType;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class EventJsonTest {

    private static final String EXAMPLE_UUID = "0193c4d5-1111-7000-8000-000000000001";
    private static final String SHOP_UUID = "0193b0c1-3333-7000-8000-000000000003";
    private static final Instant CREATED_AT = Instant.parse("2026-11-30T10:15:30Z");

    private final JsonMapper reader = JsonMapper.builder().build();

    private final EventEnvelope<ExampleCreatedEvent> envelope = EventEnvelope.of(
            new ExampleCreatedEvent(EXAMPLE_UUID, SHOP_UUID, "예시", 10_000L, "READY", CREATED_AT), 1, CREATED_AT);

    @Test
    void toJson_후_fromJson_하면_값이_같다() {
        EventEnvelope<ExampleCreatedEvent> result =
                EventJson.fromJson(EventJson.toJson(envelope), ExampleCreatedEvent.class);

        assertThat(result).isEqualTo(envelope);
    }

    @Test
    void 나노초가_있는_시간도_왕복된다() {
        Instant precise = Instant.parse("2026-11-30T10:15:30.123456789Z");
        EventEnvelope<ExampleCreatedEvent> origin = EventEnvelope.of(
                new ExampleCreatedEvent(EXAMPLE_UUID, SHOP_UUID, "예시", 1L, "OPEN", precise), 2, precise);

        assertThat(EventJson.fromJson(EventJson.toJson(origin), ExampleCreatedEvent.class)).isEqualTo(origin);
    }

    @Test
    void 시간은_ISO_8601_문자열로_나온다() {
        JsonNode root = reader.readTree(EventJson.toJson(envelope));

        assertThat(root.get("occurredAt").isString()).isTrue();
        assertThat(root.get("occurredAt").asString()).isEqualTo("2026-11-30T10:15:30Z");
        assertThat(root.get("payload").get("createdAt").asString()).isEqualTo("2026-11-30T10:15:30Z");
    }

    @Test
    void 최상위_필드는_envelope_필드뿐이다() {
        JsonNode root = reader.readTree(EventJson.toJson(envelope));

        assertThat(root.propertyNames()).containsExactlyInAnyOrder(
                "eventId", "eventType", "aggregateType", "aggregateUuid", "schemaVersion", "occurredAt", "payload");
        assertThat(root.get("aggregateType").asString()).isEqualTo("EXAMPLE");
    }

    @Test
    void payload_에는_record_필드만_나온다() {
        JsonNode payload = reader.readTree(EventJson.toJson(envelope)).get("payload");

        assertThat(payload.propertyNames()).containsExactlyInAnyOrder(
                "exampleUuid", "shopUuid", "name", "price", "status", "createdAt");    }

    @Test
    void payload_타입을_몰라도_eventType_과_eventId_를_읽는다() {
        String json = EventJson.toJson(envelope);

        assertThat(EventJson.readEventType(json)).isEqualTo(ExampleEventType.CREATED);
        assertThat(EventJson.readEventId(json)).isEqualTo(envelope.eventId());
    }

    @Test
    void 모르는_필드가_있어도_역직렬화된다() {
        String json = EventJson.toJson(envelope)
                .replace("\"exampleUuid\"", "\"newField\":\"x\",\"exampleUuid\"")
                .replace("\"eventId\"", "\"traceId\":\"t\",\"eventId\"");

        assertThat(EventJson.fromJson(json, ExampleCreatedEvent.class)).isEqualTo(envelope);
    }

    @Test
    void 깨진_JSON_이면_역직렬화_실패_예외() {
        String broken = "{\"eventId\":";

        assertErrorCode(() -> EventJson.fromJson(broken, ExampleCreatedEvent.class), EventErrorCode.EVENT_DESERIALIZE_FAILED);
        assertErrorCode(() -> EventJson.readEventId(broken), EventErrorCode.EVENT_DESERIALIZE_FAILED);
        assertErrorCode(() -> EventJson.readEventType(null), EventErrorCode.EVENT_DESERIALIZE_FAILED);
    }

    @Test
    void 역직렬화_실패_시_원인_예외를_보존한다() {
        assertThatThrownBy(() -> EventJson.fromJson("{\"eventId\":", ExampleCreatedEvent.class))
                .hasCauseInstanceOf(JacksonException.class);
    }

    @Test
    void eventId_가_없으면_예외() {
        assertErrorCode(() -> EventJson.readEventId("{\"eventType\":\"ExampleCreated\"}"), EventErrorCode.EVENT_DESERIALIZE_FAILED);
    }

    @Test
    void 다른_payload_타입으로_읽으면_예외() {
        String json = EventJson.toJson(envelope);

        assertErrorCode(() -> EventJson.fromJson(json, OtherEvent.class), EventErrorCode.EVENT_DESERIALIZE_FAILED);
    }

    private void assertErrorCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    record OtherEvent(String exampleUuid) implements EventPayload {

        @Override
        public String eventType() {
            return "Other";
        }

        @Override
        public AggregateType aggregateType() {
            return AggregateType.EXAMPLE;
        }

        @Override
        public String aggregateUuid() {
            return exampleUuid;
        }
    }
}
