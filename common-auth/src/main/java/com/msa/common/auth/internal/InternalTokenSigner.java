package com.msa.common.auth.internal;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpHeaders;

import com.msa.common.auth.AuthContextHolder;
import com.msa.common.auth.AuthHeaders;
import com.msa.common.auth.AuthUser;

/**
 * 서비스 간 호출(게이트웨이를 거치지 않는 요청)에 X-Internal-Token 을 붙인다.
 * 서명에는 나가는 요청의 X-Account-Id, X-User-Role 값을 쓴다.
 * 나가는 요청에 X-Account-Id 가 없으면 현재 요청 사용자({@link AuthContextHolder})의 계정 · 역할을 채운 뒤 서명한다.
 * 비밀 키가 없으면 토큰은 붙이지 않는다. 외부 API 호출에는 쓰지 않는다.
 */
public class InternalTokenSigner {

    private final InternalToken internalToken;

    public InternalTokenSigner(InternalToken internalToken) {
        this.internalToken = internalToken;
    }

    public Optional<String> sign(String accountId, String role) {
        return Optional.ofNullable(internalToken).map(token -> token.sign(accountId, role));
    }

    /**
     * 나가는 요청에 설정할 헤더 (이름 → 값). 계정 헤더를 채운 경우 X-Account-Id · X-User-Role 이,
     * 비밀 키가 있으면 X-Internal-Token 이 들어간다. 기존 값은 이 값으로 바꿔 쓴다.
     *
     * @param accountId 나가는 요청에 이미 있는 X-Account-Id (없으면 null)
     * @param role      나가는 요청에 이미 있는 X-User-Role (없으면 null)
     */
    public Map<String, String> outgoingHeaders(String accountId, String role) {
        Map<String, String> headers = new LinkedHashMap<>();
        String account = accountId;
        String userRole = role;
        if (account == null || account.isBlank()) {
            Optional<AuthUser> user = AuthContextHolder.current();
            if (user.isPresent()) {
                account = user.get().accountId().toString();
                userRole = user.get().role().name();
                headers.put(AuthHeaders.ACCOUNT_ID, account);
                headers.put(AuthHeaders.USER_ROLE, userRole);
            }
        }
        sign(account, userRole).ifPresent(token -> headers.put(AuthHeaders.INTERNAL_TOKEN, token));
        return headers;
    }

    public void apply(HttpHeaders headers) {
        outgoingHeaders(headers.getFirst(AuthHeaders.ACCOUNT_ID), headers.getFirst(AuthHeaders.USER_ROLE))
                .forEach(headers::set);
    }
}
