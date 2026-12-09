package com.msa.common.auth.internal;

import java.util.Collection;

import com.msa.common.auth.AuthHeaders;

import feign.RequestInterceptor;
import feign.RequestTemplate;

/**
 * 서비스 간 호출용 OpenFeign 클라이언트에만 지정한다. 전역 빈으로 등록하지 않는다 (외부 API 로 토큰이 새지 않게).
 * <pre>
 * public class InternalFeignConfig {            // @Configuration 을 붙이지 않는다
 *     &#64;Bean
 *     InternalTokenFeignInterceptor internalTokenFeignInterceptor(InternalTokenSigner signer) {
 *         return new InternalTokenFeignInterceptor(signer);
 *     }
 * }
 *
 * &#64;FeignClient(name = "shop-service", configuration = InternalFeignConfig.class)
 * </pre>
 * 동작은 {@link InternalTokenClientInterceptor} 와 같다. 현재 사용자는 요청 스레드에서만 채워지므로
 * 비동기로 Feign 을 호출하면 X-Account-Id 를 직접 넣는다.
 */
public class InternalTokenFeignInterceptor implements RequestInterceptor {

    private final InternalTokenSigner signer;

    public InternalTokenFeignInterceptor(InternalTokenSigner signer) {
        this.signer = signer;
    }

    @Override
    public void apply(RequestTemplate template) {
        signer.outgoingHeaders(first(template, AuthHeaders.ACCOUNT_ID), first(template, AuthHeaders.USER_ROLE))
                .forEach((name, value) -> {
                    template.removeHeader(name);
                    template.header(name, value);
                });
    }

    private static String first(RequestTemplate template, String name) {
        Collection<String> values = template.headers().get(name);
        return values == null ? null : values.stream().findFirst().orElse(null);
    }
}
