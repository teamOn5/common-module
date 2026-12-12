package com.msa.common.event.order;

import java.time.Instant;
import java.util.List;

/**
 * 구매 확정. completedBy 는 BUYER(구매자 확정) 또는 SYSTEM(배송 완료 후 자동 확정)이다.
 */
public record OrderCompletedEvent(
        String orderUuid,
        String orderNumber,
        String accountUuid,
        String completedBy,
        List<OrderItemLine> items,
        Instant completedAt
) implements OrderEvent {

    @Override
    public String eventType() {
        return OrderEventType.COMPLETED;
    }
}
