package com.msa.common.event.auth;

import java.time.Instant;

/**
 * 회원 탈퇴. 받는 서비스는 accountUuid 로 묶인 개인정보를 정리한다.
 */
public record AccountWithdrawnEvent(
        String accountUuid,
        Instant withdrawnAt
) implements AuthEvent {

    @Override
    public String eventType() {
        return AuthEventType.ACCOUNT_WITHDRAWN;
    }
}
