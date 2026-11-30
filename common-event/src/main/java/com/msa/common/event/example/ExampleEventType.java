package com.msa.common.event.example;

/**
 * example 이벤트의 eventType 값. 발행 측({@code eventType()})과 수신 측(switch 분기)이 같은 상수를 써서 오타를 막는다.
 */
public final class ExampleEventType {

    public static final String CREATED = "ExampleCreated";

    private ExampleEventType() {
    }
}
