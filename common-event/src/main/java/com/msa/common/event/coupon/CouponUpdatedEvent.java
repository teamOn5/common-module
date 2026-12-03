package com.msa.common.event.coupon;

import java.time.LocalDateTime;
import java.util.UUID;

public record CouponUpdatedEvent(
        UUID shopCouponUuid,
        UUID couponUuid,
        UUID shopUuid,
        String name,
        String description,
        Integer totalQuantity,
        int perUserLimit,
        LocalDateTime startAt,
        LocalDateTime endAt,
        LocalDateTime updatedAt
) implements CouponEvent {

    @Override
    public String eventType() {
        return CouponEventType.UPDATED;
    }
}
