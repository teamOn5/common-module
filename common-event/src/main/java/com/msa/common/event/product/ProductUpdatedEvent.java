package com.msa.common.event.product;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record ProductUpdatedEvent(
        UUID productUuid,
        List<String> changedFields,
        ProductSnapshot after
) implements ProductEvent {

    public ProductUpdatedEvent {
        Objects.requireNonNull(productUuid, "productUuid");
        Objects.requireNonNull(after, "after");
        changedFields = List.copyOf(changedFields);
        if (changedFields.isEmpty()) {
            throw new IllegalArgumentException("At least one changed field is required");
        }
    }

    @Override
    public String eventType() {
        return ProductEventType.UPDATED;
    }

    public record ProductSnapshot(
            UUID categoryUuid,
            String productName,
            String productDescription,
            long regularPrice,
            long salePrice,
            String representativeImageUrl,
            String productStatus,
            boolean isDisplayed
    ) {
    }
}
