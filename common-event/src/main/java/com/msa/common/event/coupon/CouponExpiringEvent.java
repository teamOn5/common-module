package com.msa.common.event.coupon;

import java.time.LocalDateTime;
import java.util.UUID;

public record CouponExpiringEvent(
        UUID userCouponUuid,
        UUID shopCouponUuid,
        UUID couponUuid,
        UUID shopUuid,
        UUID userUuid,
        String couponName,
        long minOrderAmount,
        LocalDateTime expiresAt
) implements CouponEvent {

    @Override
    public String eventType() {
        return CouponEventType.EXPIRING;
    }
}
