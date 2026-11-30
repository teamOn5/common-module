# common-event

Kafka 로 주고받는 이벤트의 공통 구조(Envelope)와 JSON 직렬화를 제공한다.
각 도메인은 payload record 만 추가하면 발행, 수신할 수 있다.

이 모듈은 Spring, spring-kafka 에 의존하지 않는다. KafkaTemplate, 리스너 연동은 각 서비스의 어댑터에서 `StringSerializer` / `StringDeserializer` 로 처리한다.
JSON 처리는 Jackson 3 (`tools.jackson`) 을 사용한다.

## 의존성

```groovy
implementation 'com.teamon5:common-event:<version>'
```

## Envelope 과 Payload

- **Payload**: 이벤트 내용물. 이벤트마다 다르며 도메인 패키지에 record 로 추가한다.
- **Envelope**: 모든 이벤트에 공통으로 붙는 송장. `eventId`, `eventType`, `aggregateType`, `aggregateUuid`, `schemaVersion`, `occurredAt`

받는 쪽은 payload 를 열기 전에 envelope 만 보고 중복 확인(`eventId`)과 분기(`eventType`)를 한다.

```json
{
  "eventId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "eventType": "ExampleCreated",
  "aggregateType": "EXAMPLE",
  "aggregateUuid": "0193c4d5-1111-7000-8000-000000000001",
  "schemaVersion": 1,
  "occurredAt": "2026-11-30T10:15:30Z",
  "payload": {
    "exampleUuid": "0193c4d5-1111-7000-8000-000000000001",
    "shopUuid": "0193b0c1-3333-7000-8000-000000000003",
    "name": "예시",
    "price": 10000,
    "status": "READY",
    "createdAt": "2026-11-30T10:15:30Z"
  }
}
```

envelope 의 `eventType`, `aggregateType`, `aggregateUuid` 는 payload 에서 채워진다. `schemaVersion` 은 `EventEnvelope.of(payload, schemaVersion)` 로 직접 넣는다.

## 패키지 구조

```
com.msa.common.event
├── EventEnvelope      송장 + payload
├── EventPayload       payload 가 구현할 인터페이스
├── AggregateType      LIVE, COUPON, PRODUCT, ORDER, PAYMENT, SHOP, USER, EXAMPLE
├── EventTopics        토픽 이름 상수 (예: example.updated)
├── EventErrorCode     직렬화/역직렬화 실패 코드
├── EventJson          String(JSON) 변환
└── example            도메인 패키지 예시
    ├── ExampleEvent         도메인 공통 인터페이스 (aggregateType, aggregateUuid 고정)
    ├── ExampleEventType     eventType 상수
    └── ExampleCreatedEvent  payload record
```

## 이벤트 추가 방법

도메인 패키지는 `example` 패키지와 같은 구조로 만든다. 아래는 live 도메인에 첫 이벤트를 추가하는 예시다.

1. 도메인 공통 인터페이스 (도메인 패키지가 없을 때 한 번만)

```java
package com.msa.common.event.live;

public interface LiveEvent extends EventPayload {

    String liveUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.LIVE;
    }

    @Override
    default String aggregateUuid() {
        return liveUuid();
    }
}
```

2. eventType 상수

```java
public final class LiveEventType {

    public static final String COUPON_UNLOCKED = "LiveCouponUnlocked";

    private LiveEventType() {
    }
}
```

3. payload record

```java
public record LiveCouponUnlockedEvent(
        String liveUuid,
        String couponUuid,
        int unlockViewerCount,
        Instant unlockedAt
) implements LiveEvent {

    @Override
    public String eventType() {
        return LiveEventType.COUPON_UNLOCKED;
    }
}
```

4. 토픽 상수 (도메인 토픽이 없을 때 한 번만)

```java
public static final String LIVE_EVENTS = "live.events";
```

### Topic 과 EventType

| | Topic | EventType |
|---|---|---|
| 의미 | Kafka 채널 (어느 서비스가 구독할지) | 메시지 안의 이벤트 이름 (어떤 payload 로 열지) |
| 예시 | `example.updated` | `ExampleCreated` |
| 위치 | `EventTopics` | `{도메인}EventType` |

### payload 작성 규칙

- record 로 작성한다 (불변).
- 식별자는 uuid(String) 만 노출한다. 내부 Long id 는 넣지 않는다.
- 금액은 `long`, 시간은 `Instant` 를 쓴다.
- 클래스명은 `{과거형 이벤트명}Event`, eventType 값은 Event 를 뺀 이름이다. (`LiveCouponUnlockedEvent` → `"LiveCouponUnlocked"`)
- 값이 늘어날 수 있는 상태 값(종료 사유 등)은 enum 대신 String 으로 둔다. 받는 쪽이 모르는 값이 와도 역직렬화가 깨지지 않는다.

## 발행 (Transactional Outbox)

```java
ExampleCreatedEvent payload = new ExampleCreatedEvent(
        exampleUuid, shopUuid, "예시", 10_000L, "READY", Instant.now());
EventEnvelope<ExampleCreatedEvent> envelope = EventEnvelope.of(payload, 1);

outboxPort.save(
        envelope.eventId(),          // outbox.event_id
        envelope.aggregateType(),    // outbox.aggregate_type
        envelope.aggregateUuid(),    // outbox.aggregate_uuid
        envelope.eventType(),        // outbox.event_type
        EventJson.toJson(envelope),  // outbox.payload
        envelope.occurredAt()        // outbox.occurred_at
);
```

Outbox Relay 는 저장된 JSON 을 그대로 보낸다. 메시지 key 는 `aggregate_uuid` 다.

```java
kafkaTemplate.send(EventTopics.EXAMPLE_EVENTS, outbox.aggregateUuid(), outbox.payload());
```

`EventEnvelope.of(payload, schemaVersion, occurredAt)` 로 발생 시각을 지정할 수 있다.

## 수신

```java
@KafkaListener(topics = EventTopics.EXAMPLE_EVENTS)
public void consume(String json) {
    String eventId = EventJson.readEventId(json);
    if (processedEventPort.exists(eventId)) {
        return;
    }

    switch (EventJson.readEventType(json)) {
        case ExampleEventType.CREATED -> {
            EventEnvelope<ExampleCreatedEvent> event = EventJson.fromJson(json, ExampleCreatedEvent.class);
            useCase.handle(event.payload());
        }
        default -> {
        }
    }
    processedEventPort.save(eventId);
}
```

| 메서드 | 용도 |
|---|---|
| `EventJson.toJson(envelope)` | outbox 저장, Kafka 발행 |
| `EventJson.fromJson(json, XxxEvent.class)` | payload 까지 역직렬화 |
| `EventJson.readEventId(json)` | payload 없이 eventId 만 (중복 확인) |
| `EventJson.readEventType(json)` | payload 없이 eventType 만 (분기) |

실패하면 `BusinessException(EVENT_SERIALIZE_FAILED / EVENT_DESERIALIZE_FAILED)` 이 발생하고 원인 예외는 cause 에 남는다.
JSON 의 eventType 과 다른 payload 타입으로 `fromJson` 하면 `EVENT_DESERIALIZE_FAILED` 가 발생한다.

## 변경 규칙

- 필드 추가는 하위 호환이다. 받는 쪽은 모르는 필드를 무시한다.
- 필드 삭제, 이름 변경, 타입 변경은 발행 시 넣는 schemaVersion 을 올리고 팀에 공유한다.

```java
EventEnvelope.of(payload, 2);
```

- `AggregateType` 에 값을 추가하면 그 값으로 발행된 이벤트를 받는 서비스도 새 버전으로 올려야 한다.
