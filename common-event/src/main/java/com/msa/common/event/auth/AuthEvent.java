package com.msa.common.event.auth;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

/**
 * 계정 단위 인증 이벤트. 계정은 user 와 같은 accountUuid 로 식별하므로 집계 타입은 USER 다.
 */
public interface AuthEvent extends EventPayload {

    String accountUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.USER;
    }

    @Override
    default String aggregateUuid() {
        return accountUuid();
    }
}
