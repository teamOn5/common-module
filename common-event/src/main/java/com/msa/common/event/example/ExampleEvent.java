package com.msa.common.event.example;

import com.msa.common.event.AggregateType;
import com.msa.common.event.EventPayload;

public interface ExampleEvent extends EventPayload {

    String exampleUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.EXAMPLE;
    }

    @Override
    default String aggregateUuid() {
        return exampleUuid();
    }
}
