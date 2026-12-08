package com.msa.common.event.live;

public final class LiveEventType {

    public static final String CREATED = "LiveCreated";
    public static final String UPDATED = "LiveUpdated";
    public static final String START_SCHEDULED = "LiveStartScheduled";
    public static final String STARTED = "LiveStarted";
    public static final String CANCELED = "LiveCanceled";
    public static final String ENDED = "LiveEnded";
    public static final String COUPON_UNLOCKED = "LiveCouponUnlocked";
    public static final String ENTERED = "LiveEntered";
    public static final String LEFT = "LiveLeft";

    private LiveEventType() {
    }
}
