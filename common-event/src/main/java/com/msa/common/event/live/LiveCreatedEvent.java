package com.msa.common.event.live;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record LiveCreatedEvent(
        UUID liveUuid,
        UUID shopUuid,
        UUID sellerUuid,
        String title,
        String description,
        String thumbnailUrl,
        String category,
        LocalDateTime scheduledStartAt,
        LocalDateTime scheduledEndAt,
        List<String> hashtags,
        List<LiveProduct> products,
        List<UUID> couponUuids,
        List<LiveHost> hosts
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.CREATED;
    }
}
