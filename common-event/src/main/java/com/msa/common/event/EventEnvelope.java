package com.msa.common.event;

import java.time.Instant;
import java.util.UUID;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;

public record EventEnvelope<T extends EventPayload>(
        String eventId,
        String eventType,
        AggregateType aggregateType,
        String aggregateUuid,
        int schemaVersion,
        Instant occurredAt,
        T payload
) {

    public EventEnvelope {
        requireText(eventId, "eventId");
        requireText(eventType, "eventType");
        requireNonNull(aggregateType, "aggregateType");
        requireText(aggregateUuid, "aggregateUuid");
        requireNonNull(occurredAt, "occurredAt");
        requireNonNull(payload, "payload");
        if (schemaVersion < 1) {
            throw invalid("schemaVersion 은 1 이상이어야 합니다: " + schemaVersion);
        }
        if (!eventType.equals(payload.eventType())) {
            throw invalid("eventType '" + eventType + "' 이 payload 의 eventType '" + payload.eventType() + "' 과 다릅니다.");
        }
    }

    public static <T extends EventPayload> EventEnvelope<T> of(T payload, int schemaVersion) {
        return of(payload, schemaVersion, Instant.now());
    }

    public static <T extends EventPayload> EventEnvelope<T> of(T payload, int schemaVersion, Instant occurredAt) {
        requireNonNull(payload, "payload");
        return new EventEnvelope<>(
                UUID.randomUUID().toString(),
                payload.eventType(),
                payload.aggregateType(),
                payload.aggregateUuid(),
                schemaVersion,
                occurredAt,
                payload
        );
    }

    public String kafkaKey() {
        return aggregateUuid;
    }

    private static void requireNonNull(Object value, String name) {
        if (value == null) {
            throw invalid(name + " 는 null 일 수 없습니다.");
        }
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw invalid(name + " 는 비어 있을 수 없습니다.");
        }
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(CommonErrorCode.INVALID_INPUT, detail);
    }
}
