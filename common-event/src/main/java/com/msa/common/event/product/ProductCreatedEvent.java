package com.msa.common.event.product;

import java.util.UUID;

public record ProductCreatedEvent(
        UUID productUuid,
        UUID shopUuid,
        UUID categoryUuid,
        String productName,
        long regularPrice,
        long salePrice,
        String representativeImageUrl,
        String productStatus,
        boolean isDisplayed
) implements ProductEvent {

    @Override
    public String eventType() {
        return ProductEventType.CREATED;
    }
}
