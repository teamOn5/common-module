package com.msa.common.event.live;

import java.util.UUID;

public record LiveLeftEvent(
        UUID liveId,
        UUID sessionId,
        UUID userId,
        String deviceId,
        String reason
) implements LiveEvent {

    @Override
    public UUID liveUuid() {
        return liveId;
    }

    @Override
    public String eventType() {
        return LiveEventType.LEFT;
    }
}
