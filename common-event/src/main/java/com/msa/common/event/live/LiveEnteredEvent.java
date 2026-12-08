package com.msa.common.event.live;

import java.util.UUID;

public record LiveEnteredEvent(
        UUID liveId,
        UUID sessionId,
        UUID userId,
        String deviceId
) implements LiveEvent {

    @Override
    public UUID liveUuid() {
        return liveId;
    }

    @Override
    public String eventType() {
        return LiveEventType.ENTERED;
    }
}
