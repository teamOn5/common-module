package com.msa.common.auth.internal;

import java.io.IOException;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

/**
 * 서비스 간 호출용 RestClient 에만 등록한다: {@code RestClient.builder().requestInterceptor(interceptor)}.
 */
public class InternalTokenClientInterceptor implements ClientHttpRequestInterceptor {

    private final InternalTokenSigner signer;

    public InternalTokenClientInterceptor(InternalTokenSigner signer) {
        this.signer = signer;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        signer.apply(request.getHeaders());
        return execution.execute(request, body);
    }
}
