package com.msa.common.event.coupon;

import java.util.UUID;

public record CouponDeactivatedEvent(
        UUID shopCouponUuid,
        UUID couponUuid,
        UUID shopUuid,
        String couponType,
        String reason
) implements CouponEvent {

    @Override
    public String eventType() {
        return CouponEventType.DEACTIVATED;
    }
}
