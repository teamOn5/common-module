package com.msa.common.event.order;

import java.time.Instant;
import java.util.List;

public record OrderPaidEvent(
        String orderUuid,
        String orderNumber,
        String accountUuid,
        String paymentUuid,
        long paidAmount,
        List<OrderItemLine> items,
        List<AppliedCoupon> coupons,
        Instant paidAt
) implements OrderEvent {

    @Override
    public String eventType() {
        return OrderEventType.PAID;
    }
}
