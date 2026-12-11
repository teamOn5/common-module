package com.msa.common.event.payment;

public final class PaymentEventType {

    public static final String APPROVED = "PaymentApproved";
    public static final String FAILED = "PaymentFailed";
    public static final String CANCELED = "PaymentCanceled";
    public static final String CANCEL_FAILED = "PaymentCancelFailed";

    private PaymentEventType() {
    }
}
