package com.msa.common.event.shop;

import java.time.LocalDateTime;
import java.util.UUID;

public record ShopUpdatedEvent(
        UUID shopUuid,
        String shopName,
        String shopDescription,
        String logoUrl,
        String bannerUrl,
        LocalDateTime updatedAt
) implements ShopEvent {

    @Override
    public String eventType() {
        return ShopEventType.UPDATED;
    }
}
