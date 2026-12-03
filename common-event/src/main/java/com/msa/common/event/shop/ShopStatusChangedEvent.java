package com.msa.common.event.shop;

import java.time.LocalDateTime;
import java.util.UUID;

public record ShopStatusChangedEvent(
        UUID shopUuid,
        String previousStatus,
        String currentStatus,
        LocalDateTime changedAt
) implements ShopEvent {

    @Override
    public String eventType() {
        return ShopEventType.STATUS_CHANGED;
    }
}
