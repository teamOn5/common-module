package com.msa.common.event.shop;

import java.time.LocalDateTime;
import java.util.UUID;

public record ShopUnsubscribedEvent(
        UUID shopUuid,
        UUID userUuid,
        LocalDateTime unsubscribedAt
) implements ShopEvent {

    @Override
    public String eventType() {
        return ShopEventType.UNSUBSCRIBED;
    }
}
