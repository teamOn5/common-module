package com.msa.common.event.order;

public record AppliedCoupon(
        String issuedCouponUuid,
        String couponUuid,
        String shopUuid,
        long discountAmount
) {
}
