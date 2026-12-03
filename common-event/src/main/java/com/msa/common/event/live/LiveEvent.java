package com.msa.common.event.live;

import java.util.UUID;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public interface LiveEvent extends EventPayload {

    UUID liveUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.LIVE;
    }

    @Override
    default String aggregateUuid() {
        return liveUuid() == null ? null : liveUuid().toString();
    }
}
