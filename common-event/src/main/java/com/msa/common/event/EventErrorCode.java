package com.msa.common.event;

import org.springframework.http.HttpStatus;

import com.msa.common.core.error.ErrorCode;

public enum EventErrorCode implements ErrorCode {

    EVENT_SERIALIZE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "EVENT5000", "이벤트를 JSON 으로 변환하지 못했습니다."),
    EVENT_DESERIALIZE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "EVENT5001", "이벤트 JSON 을 읽지 못했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;

    EventErrorCode(HttpStatus status, String code, String message) {
        this.status = status;
        this.code = code;
        this.message = message;
    }

    @Override
    public HttpStatus status() {
        return status;
    }

    @Override
    public String code() {
        return code;
    }

    @Override
    public String message() {
        return message;
    }
}
