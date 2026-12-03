package com.msa.common.event.shop;

import java.time.LocalDateTime;
import java.util.UUID;

public record ShopCreatedEvent(
        UUID shopUuid,
        UUID ownerUuid,
        String shopName,
        String shopStatus,
        LocalDateTime createdAt
) implements ShopEvent {

    @Override
    public String eventType() {
        return ShopEventType.CREATED;
    }
}
