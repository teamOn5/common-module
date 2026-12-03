package com.msa.common.event.live;

import java.time.LocalDateTime;
import java.util.UUID;

public record LiveStartedEvent(
        UUID liveUuid,
        UUID shopUuid,
        String shopName,
        String title,
        String thumbnailUrl,
        String playbackUrl,
        LocalDateTime actualStartAt,
        LocalDateTime scheduledEndAt
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.STARTED;
    }
}
