package com.msa.common.event.shop;

import java.util.UUID;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public interface ShopEvent extends EventPayload {

    UUID shopUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.SHOP;
    }

    @Override
    default String aggregateUuid() {
        return shopUuid() == null ? null : shopUuid().toString();
    }
}
