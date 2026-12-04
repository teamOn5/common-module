package com.msa.common.event.order;

import java.time.Instant;
import java.util.List;

public record OrderCreatedEvent(
        String orderUuid,
        String orderNumber,
        String accountUuid,
        String orderSource,
        String orderName,
        long totalProductAmount,
        long totalDiscountAmount,
        long totalDeliveryFee,
        long finalPaymentAmount,
        List<OrderItemLine> items,
        List<AppliedCoupon> coupons,
        Instant orderedAt
) implements OrderEvent {

    @Override
    public String eventType() {
        return OrderEventType.CREATED;
    }
}
