package com.msa.common.event.order;

import java.time.Instant;
import java.util.List;

public record OrderDeliveryUpdatedEvent(
        String orderUuid,
        String orderShopUuid,
        String shopUuid,
        String accountUuid,
        String deliveryStatus,
        String courierCompany,
        String trackingNumber,
        List<String> orderItemUuids,
        Instant updatedAt
) implements OrderEvent {

    @Override
    public String eventType() {
        return OrderEventType.DELIVERY_UPDATED;
    }
}
