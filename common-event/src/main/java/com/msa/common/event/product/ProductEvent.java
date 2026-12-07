package com.msa.common.event.product;

import java.util.UUID;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public interface ProductEvent extends EventPayload {

    UUID productUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.PRODUCT;
    }

    @Override
    default String aggregateUuid() {
        return productUuid() == null ? null : productUuid().toString();
    }
}
