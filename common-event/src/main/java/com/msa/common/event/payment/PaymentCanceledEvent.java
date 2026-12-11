package com.msa.common.event.payment;

import java.time.Instant;
import java.util.List;

public record PaymentCanceledEvent(
        String paymentUuid,
        String orderUuid,
        String cancelRequestUuid,
        String cancelType,
        List<String> orderItemUuids,
        long canceledAmount,
        String reason,
        Instant canceledAt
) implements PaymentEvent {

    @Override
    public String eventType() {
        return PaymentEventType.CANCELED;
    }
}
