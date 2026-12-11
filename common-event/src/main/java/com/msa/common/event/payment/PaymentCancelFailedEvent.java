package com.msa.common.event.payment;

import java.time.Instant;

public record PaymentCancelFailedEvent(
        String paymentUuid,
        String orderUuid,
        String cancelRequestUuid,
        String failCode,
        String failMessage,
        Instant failedAt
) implements PaymentEvent {

    @Override
    public String eventType() {
        return PaymentEventType.CANCEL_FAILED;
    }
}
