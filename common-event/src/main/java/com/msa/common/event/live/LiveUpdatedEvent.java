package com.msa.common.event.live;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LiveUpdatedEvent(
        UUID liveUuid,
        UUID shopUuid,
        String title,
        String description,
        String thumbnailUrl,
        String category,
        LocalDateTime scheduledStartAt,
        LocalDateTime scheduledEndAt,
        List<String> hashtags,
        List<LiveProduct> products,
        List<UUID> couponUuids,
        boolean scheduleChanged,
        LocalDateTime updatedAt
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.UPDATED;
    }
}
