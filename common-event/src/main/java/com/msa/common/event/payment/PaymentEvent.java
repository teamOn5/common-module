package com.msa.common.event.payment;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public interface PaymentEvent extends EventPayload {

    String paymentUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.PAYMENT;
    }

    @Override
    default String aggregateUuid() {
        return paymentUuid();
    }
}
