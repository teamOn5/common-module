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
- **Envelope**: 모든 이벤트에 공통으로 붙는 송장. `eventId`, `eventType`, `aggregateType`, `aggregateUuid`, `occurredAt`

받는 쪽은 payload 를 열기 전에 envelope 만 보고 중복 확인(`eventId`)과 분기(`eventType`)를 한다.

```json
{
  "eventId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "eventType": "ExampleCreated",
  "aggregateType": "EXAMPLE",
  "aggregateUuid": "0193c4d5-1111-7000-8000-000000000001",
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

envelope 의 `eventType`, `aggregateType`, `aggregateUuid` 는 payload 에서 채워진다.

## 패키지 구조

```
com.msa.common.event
├── EventEnvelope      송장 + payload
├── EventPayload       payload 가 구현할 인터페이스
├── AggregateType      LIVE, COUPON, PRODUCT, ORDER, PAYMENT, SHOP, USER, EXAMPLE
├── EventTopics        토픽 이름 상수 (도메인당 하나)
├── EventErrorCode     직렬화/역직렬화 실패 코드
├── EventJson          String(JSON) 변환
├── example            도메인 패키지 예시
│   ├── ExampleEvent         도메인 공통 인터페이스 (aggregateType, aggregateUuid 고정)
│   ├── ExampleEventType     eventType 상수
│   └── ExampleCreatedEvent  payload record
├── live               라이브 이벤트
│   ├── LiveEvent, LiveEventType
│   ├── LiveProduct                    라이브 상품 (productUuid, productOptionUuid)
│   ├── LiveCancelReason, LiveEndReason 취소/종료 사유 상수
│   └── Live...Event                   payload record 9개
├── coupon             쿠폰 이벤트
│   ├── CouponEvent, CouponEventType
│   ├── CouponType                     쿠폰 유형 상수 (GENERAL, LIVE)
│   ├── CouponDeactivateReason         비활성화 사유 상수
│   └── Coupon...Event                 payload record 4개
├── shop               쇼핑몰 이벤트
│   ├── ShopEvent, ShopEventType
│   ├── ShopStatus                     쇼핑몰 상태 상수 (PENDING, ACTIVE, INACTIVE, SUSPENDED)
│   └── Shop...Event                   payload record 6개
├── product            상품 이벤트
│   ├── ProductEvent, ProductEventType
│   └── Product...Event                payload record 4개
├── order              주문 이벤트
│   ├── OrderEvent, OrderEventType
│   ├── OrderItemLine                  주문 상품 줄
│   ├── AppliedCoupon                  적용 쿠폰
│   └── Order...Event                  payload record 6개
├── payment            결제 이벤트
│   ├── PaymentEvent, PaymentEventType
│   └── Payment...Event                payload record 4개
└── auth               인증(계정) 이벤트
    ├── AuthEvent, AuthEventType
    └── Account...Event                payload record 1개
```

## 라이브 이벤트

토픽은 모두 `live.events`, key 는 `liveUuid` 다.

| eventType | payload | 수신 | 내용 |
|---|---|---|---|
| `LiveCreated` | `LiveCreatedEvent` | 알림, 검색 | 라이브 생성 |
| `LiveUpdated` | `LiveUpdatedEvent` | 알림, 검색 | 라이브 정보, 상품, 쿠폰 수정 (변경 후 전체 목록) |
| `LiveStartScheduled` | `LiveStartScheduledEvent` | 알림 | 시작 예정 시각 도달 |
| `LiveStarted` | `LiveStartedEvent` | 알림, 검색, 라이브 소켓 | 방송 시작 |
| `LiveCanceled` | `LiveCanceledEvent` | 알림, 검색 | 라이브 취소 (`LiveCancelReason`) |
| `LiveEnded` | `LiveEndedEvent` | 검색 | 방송 종료 (`LiveEndReason`) |
| `LiveCouponUnlocked` | `LiveCouponUnlockedEvent` | 라이브 소켓 | 누적 접속자 조건 도달로 쿠폰 언락 |
| `LiveEntered` | `LiveEnteredEvent` | 라이브 소켓 | 사용자가 라이브에 입장 (`liveId`, `sessionId`, `userId`, `deviceId`) |
| `LiveLeft` | `LiveLeftEvent` | 라이브 소켓 | 사용자가 라이브에서 퇴장 (`reason`: `USER_EXIT`) |

## 쿠폰 이벤트

토픽은 모두 `coupon.events` 다. key 는 `shopCouponUuid` (쇼핑몰 쿠폰 발행) 이고, `CouponReservationCanceled` 만 `userCouponUuid` 다.

| eventType | payload | 수신 | 내용 |
|---|---|---|---|
| `CouponUpdated` | `CouponUpdatedEvent` | 라이브, 숏폼 | 쿠폰 발행 수정 (쿠폰명·설명, 수량, 인당 제한, 발급 기간). `totalQuantity` 가 null 이면 무제한 |
| `CouponDeactivated` | `CouponDeactivatedEvent` | 라이브 | 발행 비활성화·삭제·기간 만료 (`CouponType`, `CouponDeactivateReason`). 이미 받은 쿠폰은 계속 사용 가능 |
| `CouponExpiring` | `CouponExpiringEvent` | 알림 | 사용자 쿠폰 만료 임박 |
| `CouponReservationCanceled` | `CouponReservationCanceledEvent` | 미정 | 주문 생성 중 예약한 사용자 쿠폰 취소 (`orderUuid`, `userCouponUuid`, `reason`). |

## 쇼핑몰 이벤트

토픽은 모두 `shop.events`, key 는 `shopUuid` 다. 구독·초대 이벤트도 같은 key 라 같은 쇼핑몰의 이벤트는 모두 순서가 보장된다.

| eventType | payload | 수신 | 내용 |
|---|---|---|---|
| `ShopCreated` | `ShopCreatedEvent` | 관리자, 검색, Read DB | 쇼핑몰 개설 신청 (최초 상태 `PENDING`) |
| `ShopUpdated` | `ShopUpdatedEvent` | 라이브, 숏폼, 검색, Read DB | 이름, 소개, 로고, 배너 수정. `updatedAt` 보다 오래된 이벤트는 반영하지 않는다 |
| `ShopStatusChanged` | `ShopStatusChangedEvent` | 라이브, 숏폼, 상품, 검색, 알림, Read DB | 승인, 정지, 운영 중단 (`ShopStatus`, 변경 전·후 상태) |
| `ShopSubscribed` | `ShopSubscribedEvent` | 알림, 검색, Read DB | 쇼핑몰 구독 |
| `ShopUnsubscribed` | `ShopUnsubscribedEvent` | 알림, 검색, Read DB | 쇼핑몰 구독 취소 |
| `ShopStaffInvited` | `ShopStaffInvitedEvent` | 알림 | 직원 초대 |

## 상품 이벤트

토픽은 모두 `product.events`, key 는 `productUuid` 다.

| eventType | payload | 수신 | 내용 |
|---|---|---|---|
| `ProductCreated` | `ProductCreatedEvent` | 없음 (검색은 발행 후 인덱스 등록) | 상품 등록 완료 (판매중일 때만 검색 노출) |
| `ProductUpdated` | `ProductUpdatedEvent` | 회원, 라이브, 숏폼 | 상품 정보 수정. `changedFields` (`ProductUpdateField` 상수) 와 변경 후 전체 정보(`after`) |
| `ProductDeleted` | `ProductDeletedEvent` | 라이브, 장바구니, 숏폼 | 상품 소프트 삭제 |
| `ProductSoldOut` | `ProductSoldOutEvent` | 라이브, 장바구니, 숏폼 | 옵션 재고가 0 이 됨 (`allOptionsSoldOut` 으로 전 옵션 품절 여부 구분) |

## 주문 이벤트

토픽은 모두 `order.events`, key 는 `orderUuid` 다. 같은 주문의 생성 → 결제 → 취소 요청 → 취소 순서가 보장된다.

| eventType | payload | 수신 | 내용 |
|---|---|---|---|
| `OrderCreated` | `OrderCreatedEvent` | 결제, 알림 | 주문 생성 (재고·쿠폰 예약은 주문 생성 중 동기 호출로 처리) |
| `OrderPaid` | `OrderPaidEvent` | 상품, 쿠폰, 장바구니, 알림, 라이브, 숏폼 | 결제 완료. 재고·쿠폰 확정, 장바구니 삭제, 판매 집계 |
| `OrderCancelRequested` | `OrderCancelRequestedEvent` | 결제 | 취소 요청. 결제 취소·환불 처리 (재고·쿠폰은 건드리지 않음) |
| `OrderCanceled` | `OrderCanceledEvent` | 상품, 쿠폰, 알림, 라이브, 숏폼 | 취소 확정. `wasPaid` 로 재고 예약 해제/복원 구분, `canceledItems`·`restoredCoupons` 만 복구 |
| `OrderDeliveryUpdated` | `OrderDeliveryUpdatedEvent` | 알림 | 쇼핑몰별(`orderShopUuid`) 배송 상태 변경 |
| `OrderCompleted` | `OrderCompletedEvent` | 정산, 알림, 마이페이지 | 구매 확정. `completedBy` 는 `BUYER`(구매자) 또는 `SYSTEM`(배송 완료 후 자동). `items` 로 쇼핑몰별 정산 금액을 계산한다 |

## 결제 이벤트

토픽은 모두 `payment.events`, key 는 `paymentUuid` 다.

| eventType | payload | 수신 | 내용 |
|---|---|---|---|
| `PaymentApproved` | `PaymentApprovedEvent` | 주문 | 결제 승인 성공 |
| `PaymentFailed` | `PaymentFailedEvent` | 주문 | 결제 실패 확정 (`failCode`, `failMessage`) |
| `PaymentCanceled` | `PaymentCanceledEvent` | 주문 | 결제 전 취소, 만료, 환불 성공. `reason` 은 `CANCEL_REQUESTED` 또는 `EXPIRED`. 만료면 `cancelRequestUuid` 가 null, `orderItemUuids` 가 빈 목록(주문 전체) |
| `PaymentCancelFailed` | `PaymentCancelFailedEvent` | 주문 | 취소·환불 실패 확정 |

## 인증 이벤트

토픽은 모두 `auth.events`, key 는 `accountUuid` 다. 계정은 user 와 같은 식별자를 쓰므로 집계 타입은 `USER` 다.

| eventType | payload | 수신 | 내용 |
|---|---|---|---|
| `AccountWithdrawn` | `AccountWithdrawnEvent` | 주문, 회원 | 회원 탈퇴. 주문은 결제 전 주문을 정리하고, 회원은 프로필·배송지를 삭제한다 |

## 이벤트 추가 방법

도메인 패키지는 `example`, `live` 패키지와 같은 구조로 만든다. 아래는 live 패키지의 코드다.

1. 도메인 공통 인터페이스 (도메인 패키지가 없을 때 한 번만)

```java
package com.msa.common.event.live;

public interface LiveEvent extends EventPayload {

    UUID liveUuid();

    @Override
    default AggregateType aggregateType() {
        return AggregateType.LIVE;
    }

    @Override
    default String aggregateUuid() {
        return liveUuid() == null ? null : liveUuid().toString();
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
        UUID liveUuid,
        UUID shopUuid,
        UUID couponUuid,
        int unlockViewerCount,
        int cumulativeViewerCount,
        LocalDateTime unlockedAt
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

토픽은 이벤트마다 나누지 않고 도메인당 하나로 둔다. Kafka 는 같은 파티션 안에서만 순서를 보장하므로, 토픽이 나뉘면 같은 aggregate 의 이벤트 순서가 어긋날 수 있다 (예: `LiveEnded` 를 `LiveStarted` 보다 먼저 처리).
받는 쪽은 도메인 토픽을 구독하고 `eventType` 으로 필요한 이벤트만 처리한다.

### payload 작성 규칙

- record 로 작성한다 (불변).
- 식별자는 uuid(`UUID` 또는 String) 만 노출한다. 내부 Long id 는 넣지 않는다.
- 금액은 `long` 을 쓴다.
- 시간은 ISO-8601 문자열로 나간다. `LocalDateTime` 은 시간대 없이 나가므로 (`2026-12-03T19:00:00`) 발행과 수신이 같은 시간대(KST)를 기준으로 한다.
- 클래스명은 `{과거형 이벤트명}Event`, eventType 값은 Event 를 뺀 이름이다. (`LiveCouponUnlockedEvent` → `"LiveCouponUnlocked"`)
- 값이 늘어날 수 있는 상태 값(종료 사유 등)은 enum 대신 String 으로 둔다. 받는 쪽이 모르는 값이 와도 역직렬화가 깨지지 않는다.

## 발행 (Transactional Outbox)

```java
ExampleCreatedEvent payload = new ExampleCreatedEvent(
        exampleUuid, shopUuid, "예시", 10_000L, "READY", Instant.now());
EventEnvelope<ExampleCreatedEvent> envelope = EventEnvelope.of(payload);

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

`EventEnvelope.of(payload, occurredAt)` 로 발생 시각을 지정할 수 있다.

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
- 필드 삭제, 이름 변경, 타입 변경은 하위 호환이 깨진다. 팀에 먼저 공유하고, 받는 쪽이 모두 새 버전으로 올린 뒤 발행 쪽을 바꾼다.

- `AggregateType` 에 값을 추가하면 그 값으로 발행된 이벤트를 받는 서비스도 새 버전으로 올려야 한다.
