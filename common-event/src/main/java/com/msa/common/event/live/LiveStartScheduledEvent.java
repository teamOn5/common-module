package com.msa.common.event.live;

import java.time.LocalDateTime;
import java.util.UUID;

public record LiveStartScheduledEvent(
        UUID liveUuid,
        UUID shopUuid,
        UUID sellerUuid,
        String title,
        LocalDateTime scheduledStartAt,
        LocalDateTime autoCancelAt
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.START_SCHEDULED;
    }
}
