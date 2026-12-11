package com.msa.common.event.payment;

import java.time.Instant;

public record PaymentFailedEvent(
        String paymentUuid,
        String orderUuid,
        String failCode,
        String failMessage,
        Instant failedAt
) implements PaymentEvent {

    @Override
    public String eventType() {
        return PaymentEventType.FAILED;
    }
}
