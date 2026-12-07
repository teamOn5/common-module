package com.msa.common.event.product;

import java.util.Objects;
import java.util.UUID;

public record ProductSoldOutEvent(
        UUID productUuid,
        UUID optionCombinationUuid,
        boolean allOptionsSoldOut
) implements ProductEvent {

    public ProductSoldOutEvent {
        Objects.requireNonNull(productUuid, "productUuid");
        Objects.requireNonNull(optionCombinationUuid, "optionCombinationUuid");
    }

    @Override
    public String eventType() {
        return ProductEventType.SOLD_OUT;
    }
}
