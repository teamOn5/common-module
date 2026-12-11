package com.msa.common.event.payment;

import java.time.Instant;

public record PaymentApprovedEvent(
        String paymentUuid,
        String orderUuid,
        long approvedAmount,
        String method,
        Instant approvedAt
) implements PaymentEvent {

    @Override
    public String eventType() {
        return PaymentEventType.APPROVED;
    }
}
