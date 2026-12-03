package com.msa.common.event.live;

import java.time.LocalDateTime;
import java.util.UUID;

public record LiveCanceledEvent(
        UUID liveUuid,
        UUID shopUuid,
        String title,
        LocalDateTime scheduledStartAt,
        String reason
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.CANCELED;
    }
}
