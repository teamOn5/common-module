package com.msa.common.event.coupon;

import java.time.Instant;
import java.util.UUID;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public record CouponReservationCanceledEvent(
    UUID orderUuid,
    UUID userCouponUuid,
    UUID shopUuid,
    String reason,
    Instant canceledAt) implements EventPayload {

    @Override
    public String eventType() {
        return CouponEventType.RESERVATION_CANCELED;
    }

    @Override
    public AggregateType aggregateType() {
        return AggregateType.COUPON;
    }

    @Override
    public String aggregateUuid() {
        return userCouponUuid.toString();
    }
}
