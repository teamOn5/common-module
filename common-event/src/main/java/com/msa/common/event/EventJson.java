package com.msa.common.event;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

public final class EventJson {

    private static final JsonMapper MAPPER = JsonMapper.builder()
            .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private EventJson() {
    }

    public static String toJson(EventEnvelope<?> envelope) {
        if (envelope == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "envelope 는 null 일 수 없습니다.");
        }
        try {
            return MAPPER.writeValueAsString(envelope);
        } catch (JacksonException e) {
            throw new BusinessException(EventErrorCode.EVENT_SERIALIZE_FAILED, e);
        }
    }

    public static <T extends EventPayload> EventEnvelope<T> fromJson(String json, Class<T> payloadType) {
        if (payloadType == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT, "payloadType 은 null 일 수 없습니다.");
        }
        JavaType type = MAPPER.getTypeFactory().constructParametricType(EventEnvelope.class, payloadType);
        try {
            return MAPPER.readValue(requireJson(json), type);
        } catch (JacksonException e) {
            throw new BusinessException(EventErrorCode.EVENT_DESERIALIZE_FAILED, e);
        }
    }

    public static String readEventType(String json) {
        return readText(json, "eventType");
    }

    public static String readEventId(String json) {
        return readText(json, "eventId");
    }

    private static String readText(String json, String field) {
        JsonNode node;
        try {
            node = MAPPER.readTree(requireJson(json)).path(field);
        } catch (JacksonException e) {
            throw new BusinessException(EventErrorCode.EVENT_DESERIALIZE_FAILED, e);
        }
        if (!node.isString() || node.asString().isBlank()) {
            throw new BusinessException(EventErrorCode.EVENT_DESERIALIZE_FAILED, field + " 가 없거나 문자열이 아닙니다.");
        }
        return node.asString();
    }

    private static String requireJson(String json) {
        if (json == null || json.isBlank()) {
            throw new BusinessException(EventErrorCode.EVENT_DESERIALIZE_FAILED, "JSON 이 비어 있습니다.");
        }
        return json;
    }
}
