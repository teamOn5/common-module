package com.msa.common.auth.internal;

import org.springframework.context.annotation.Bean;

/**
 * url 을 지정한 내부 호출 클라이언트에 지정한다: {@code @FeignClient(name = "shop-service", url = "...", configuration = InternalFeignConfig.class)}.
 * {@code @Configuration} 이 아니므로 지정한 클라이언트에만 적용된다.
 */
public class InternalFeignConfig {

    @Bean
    public InternalTokenFeignInterceptor internalTokenFeignInterceptor(InternalTokenSigner signer) {
        return new InternalTokenFeignInterceptor(signer);
    }
}
