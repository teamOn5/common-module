package com.msa.common.event.order;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public interface OrderEvent extends EventPayload {

    String orderUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.ORDER;
    }

    @Override
    default String aggregateUuid() {
        return orderUuid();
    }
}
