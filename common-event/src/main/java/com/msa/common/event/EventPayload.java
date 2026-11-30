package com.msa.common.event;

/**
 * 이벤트 내용물. 작성 규칙:
 * <ul>
 *     <li>record 로 작성한다 (불변).</li>
 *     <li>식별자는 uuid(String) 만 노출한다. 내부 Long id 는 넣지 않는다.</li>
 *     <li>금액은 long, 시간은 Instant 를 쓴다.</li>
 *     <li>클래스명은 {@code {과거형 이벤트명}Event}, eventType 값은 Event 를 뺀 이름이다.
 *         (예: LiveCouponUnlockedEvent → "LiveCouponUnlocked")</li>
 * </ul>
 */
public interface EventPayload {

    String eventType();

    AggregateType aggregateType();

    String aggregateUuid();
}
