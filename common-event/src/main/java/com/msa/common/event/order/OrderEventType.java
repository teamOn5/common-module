package com.msa.common.event.order;

public final class OrderEventType {

    public static final String CREATED = "OrderCreated";
    public static final String PAID = "OrderPaid";
    public static final String CANCEL_REQUESTED = "OrderCancelRequested";
    public static final String CANCELED = "OrderCanceled";
    public static final String DELIVERY_UPDATED = "OrderDeliveryUpdated";
    public static final String COMPLETED = "OrderCompleted";

    private OrderEventType() {
    }
}
