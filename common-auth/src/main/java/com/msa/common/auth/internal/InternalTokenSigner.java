package com.msa.common.auth.internal;

import java.util.Optional;

import org.springframework.http.HttpHeaders;

import com.msa.common.auth.AuthHeaders;

/**
 * 서비스 간 호출(게이트웨이를 거치지 않는 요청)에 X-Internal-Token 을 붙인다.
 * 서명에는 나가는 요청의 X-Account-Id, X-User-Role 값을 쓴다. 비밀 키가 없으면 아무것도 붙이지 않는다.
 * 외부 API 호출에는 쓰지 않는다.
 */
public class InternalTokenSigner {

    private final InternalToken internalToken;

    public InternalTokenSigner(InternalToken internalToken) {
        this.internalToken = internalToken;
    }

    public Optional<String> sign(String accountId, String role) {
        return Optional.ofNullable(internalToken).map(token -> token.sign(accountId, role));
    }

    public void apply(HttpHeaders headers) {
        sign(headers.getFirst(AuthHeaders.ACCOUNT_ID), headers.getFirst(AuthHeaders.USER_ROLE))
                .ifPresent(value -> headers.set(AuthHeaders.INTERNAL_TOKEN, value));
    }
}
