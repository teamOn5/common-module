package com.msa.common.event.live;

import java.time.LocalDateTime;
import java.util.UUID;

public record LiveEndedEvent(
        UUID liveUuid,
        UUID shopUuid,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        String reason
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.ENDED;
    }
}
