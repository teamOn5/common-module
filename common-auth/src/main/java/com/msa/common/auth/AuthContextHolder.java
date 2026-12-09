package com.msa.common.auth;

import java.util.Optional;
import java.util.UUID;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;

/**
 * 요청 스레드의 현재 사용자. {@link AccessRuleFilter} 가 요청마다 채우고 요청이 끝나면 비운다.
 * 비동기 스레드(@Async, Kafka 컨슈머, 스케줄러)에서는 비어 있으므로 값을 직접 넘긴다.
 */
public final class AuthContextHolder {

    private static final ThreadLocal<AuthUser> CURRENT = new ThreadLocal<>();

    private AuthContextHolder() {
    }

    public static Optional<AuthUser> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static AuthUser require() {
        return current().orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED, "no authenticated user"));
    }

    public static Optional<UUID> currentAccountId() {
        return current().map(AuthUser::accountId);
    }

    static void set(AuthUser user) {
        if (user == null) {
            CURRENT.remove();
        } else {
            CURRENT.set(user);
        }
    }

    static void clear() {
        CURRENT.remove();
    }
}
