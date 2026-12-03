package com.msa.common.event.live;

import java.time.LocalDateTime;
import java.util.UUID;

public record LiveCouponUnlockedEvent(
        UUID liveUuid,
        UUID shopUuid,
        UUID couponUuid,
        int unlockViewerCount,
        int cumulativeViewerCount,
        LocalDateTime unlockedAt
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.COUPON_UNLOCKED;
    }
}
