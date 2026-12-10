package com.msa.common.auth.internal;

import java.util.Collection;

import com.msa.common.auth.AuthHeaders;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import feign.Target;

/**
 * OpenFeign 서비스 간 호출에 X-Internal-Token 을 붙인다. 동작은 {@link InternalTokenClientInterceptor} 와 같다.
 * common-auth 가 {@link #serviceDiscoveryOnly(InternalTokenSigner)} 를 전역으로 등록하므로 보통은 설정할 것이 없다.
 * url 을 지정한 내부 호출 클라이언트에는 {@link InternalFeignConfig} 를 지정한다.
 */
public class InternalTokenFeignInterceptor implements RequestInterceptor {

    private final InternalTokenSigner signer;
    private final boolean serviceDiscoveryOnly;

    public InternalTokenFeignInterceptor(InternalTokenSigner signer) {
        this(signer, false);
    }

    private InternalTokenFeignInterceptor(InternalTokenSigner signer, boolean serviceDiscoveryOnly) {
        this.signer = signer;
        this.serviceDiscoveryOnly = serviceDiscoveryOnly;
    }

    /**
     * url 없이 서비스 이름으로 호출하는 클라이언트({@code http://{name}})에만 서명한다. 외부 API 클라이언트는 건드리지 않는다.
     */
    public static InternalTokenFeignInterceptor serviceDiscoveryOnly(InternalTokenSigner signer) {
        return new InternalTokenFeignInterceptor(signer, true);
    }

    @Override
    public void apply(RequestTemplate template) {
        if (serviceDiscoveryOnly && !isServiceDiscoveryTarget(template.feignTarget())) {
            return;
        }
        signer.outgoingHeaders(first(template, AuthHeaders.ACCOUNT_ID), first(template, AuthHeaders.USER_ROLE))
                .forEach((name, value) -> {
                    template.removeHeader(name);
                    template.header(name, value);
                });
    }

    static boolean isServiceDiscoveryTarget(Target<?> target) {
        if (target == null || target.name() == null || target.url() == null) {
            return false;
        }
        String url = target.url();
        int scheme = url.indexOf("://");
        String rest = scheme < 0 ? url : url.substring(scheme + 3);
        int end = rest.length();
        for (char stop : new char[] {'/', ':', '?', '#'}) {
            int index = rest.indexOf(stop);
            if (index >= 0 && index < end) {
                end = index;
            }
        }
        return rest.substring(0, end).equalsIgnoreCase(target.name());
    }

    private static String first(RequestTemplate template, String name) {
        Collection<String> values = template.headers().get(name);
        return values == null ? null : values.stream().findFirst().orElse(null);
    }
}
