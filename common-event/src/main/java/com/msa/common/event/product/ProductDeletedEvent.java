package com.msa.common.event.product;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ProductDeletedEvent(
        UUID productUuid,
        Instant deletedAt
) implements ProductEvent {

    public ProductDeletedEvent {
        Objects.requireNonNull(productUuid, "productUuid");
        Objects.requireNonNull(deletedAt, "deletedAt");
    }

    @Override
    public String eventType() {
        return ProductEventType.DELETED;
    }
}
