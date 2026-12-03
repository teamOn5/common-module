package com.msa.common.event.coupon;

import java.util.UUID;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public interface CouponEvent extends EventPayload {

    UUID shopCouponUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.COUPON;
    }

    @Override
    default String aggregateUuid() {
        return shopCouponUuid() == null ? null : shopCouponUuid().toString();
    }
}
