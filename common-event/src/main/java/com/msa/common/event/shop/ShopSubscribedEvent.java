package com.msa.common.event.shop;

import java.time.LocalDateTime;
import java.util.UUID;

public record ShopSubscribedEvent(
        UUID shopUuid,
        UUID userUuid,
        LocalDateTime subscribedAt
) implements ShopEvent {

    @Override
    public String eventType() {
        return ShopEventType.SUBSCRIBED;
    }
}
