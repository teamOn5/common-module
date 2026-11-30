package com.msa.common.event.example;

import java.time.Instant;

public record ExampleCreatedEvent(
        String exampleUuid,
        String shopUuid,
        String name,
        long price,
        String status,
        Instant createdAt
) implements ExampleEvent {

    @Override
    public String eventType() {
        return ExampleEventType.CREATED;
    }
}
