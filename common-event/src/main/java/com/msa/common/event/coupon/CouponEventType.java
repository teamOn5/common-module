package com.msa.common.event.coupon;

public final class CouponEventType {

    public static final String UPDATED = "CouponUpdated";
    public static final String DEACTIVATED = "CouponDeactivated";
    public static final String EXPIRING = "CouponExpiring";
    public static final String RESERVATION_CANCELED = "CouponReservationCanceled";

    private CouponEventType() {
    }
}
