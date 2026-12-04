package com.msa.common.event.order;

import java.time.Instant;
import java.util.List;

public record OrderCanceledEvent(
        String orderUuid,
        String orderNumber,
        String accountUuid,
        String cancelType,
        boolean wasPaid,
        List<OrderItemLine> canceledItems,
        List<AppliedCoupon> restoredCoupons,
        long refundedAmount,
        String reason,
        String cancelRequestUuid,
        Instant canceledAt
) implements OrderEvent {

    @Override
    public String eventType() {
        return OrderEventType.CANCELED;
    }
}
