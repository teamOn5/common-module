package com.msa.common.event.order;

import java.time.Instant;
import java.util.List;

public record OrderCancelRequestedEvent(
        String orderUuid,
        String cancelRequestUuid,
        String accountUuid,
        String cancelType,
        List<String> orderItemUuids,
        long refundAmount,
        String requestedBy,
        String reason,
        String reasonDetail,
        Instant requestedAt
) implements OrderEvent {

    @Override
    public String eventType() {
        return OrderEventType.CANCEL_REQUESTED;
    }
}
