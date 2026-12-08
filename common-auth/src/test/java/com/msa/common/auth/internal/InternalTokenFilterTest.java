package com.msa.common.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.msa.common.auth.AuthHeaders;

class InternalTokenFilterTest {

    private static final Instant NOW = Instant.ofEpochSecond(1765152000L);
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final InternalToken TOKEN = new InternalToken(InternalTokenTest.SECRET, CLOCK, Duration.ofSeconds(60));
    private static final List<String> EXCLUDED = List.of("/actuator/**", "/v3/api-docs/**");
    private static final String ACCOUNT = InternalTokenTest.ACCOUNT;

    private static MockHttpServletRequest request(String path, String token, String role) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.addHeader(AuthHeaders.ACCOUNT_ID, ACCOUNT);
        request.addHeader(AuthHeaders.USER_ROLE, role);
        if (token != null) {
            request.addHeader(AuthHeaders.INTERNAL_TOKEN, token);
        }
        return request;
    }

    private static MockFilterChain run(InternalTokenFilter.Mode mode, MockHttpServletRequest request, MockHttpServletResponse response)
            throws Exception {
        MockFilterChain chain = new MockFilterChain();
        new InternalTokenFilter(TOKEN, mode, EXCLUDED, CLOCK).doFilter(request, response, chain);
        return chain;
    }

    @Test
    void ENFORCE_는_올바른_토큰이면_통과시킨다() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = run(InternalTokenFilter.Mode.ENFORCE,
                request("/api/v1/orders", TOKEN.sign(ACCOUNT, "MEMBER"), "MEMBER"), response);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void ENFORCE_는_토큰이_없거나_헤더를_위조하면_401_로_막는다() throws Exception {
        for (MockHttpServletRequest request : List.of(
                request("/api/v1/orders", null, "MEMBER"),
                request("/api/v1/orders", TOKEN.sign(ACCOUNT, "MEMBER"), "MANAGER"))) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = run(InternalTokenFilter.Mode.ENFORCE, request, response);

            assertThat(chain.getRequest()).isNull();
            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(response.getHeader(HttpHeaders.CONTENT_TYPE)).startsWith("application/json");
            assertThat(response.getContentAsString())
                    .contains("\"status\":401", "\"code\":\"COMMON4010\"", "\"data\":null", "\"errors\":null");
        }
    }

    @Test
    void LOG_는_실패해도_통과시킨다() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = run(InternalTokenFilter.Mode.LOG, request("/api/v1/orders", null, "MEMBER"), response);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void 제외_경로와_OFF_는_검사하지_않는다() throws Exception {
        MockHttpServletResponse excluded = new MockHttpServletResponse();
        assertThat(run(InternalTokenFilter.Mode.ENFORCE, request("/actuator/health", null, "MEMBER"), excluded).getRequest()).isNotNull();

        MockHttpServletResponse off = new MockHttpServletResponse();
        assertThat(run(InternalTokenFilter.Mode.OFF, request("/api/v1/orders", null, "MEMBER"), off).getRequest()).isNotNull();
    }

    @Test
    void 비밀_키가_없으면_검사하지_않는다() throws Exception {
        MockFilterChain chain = new MockFilterChain();
        new InternalTokenFilter(null, InternalTokenFilter.Mode.LOG, EXCLUDED, CLOCK)
                .doFilter(request("/api/v1/orders", null, "MEMBER"), new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void 서비스_간_호출에_서명을_붙이면_ENFORCE_를_통과한다() throws Exception {
        InternalTokenSigner signer = new InternalTokenSigner(TOKEN);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/internal/shops/1");
        HttpHeaders outgoing = new HttpHeaders();
        signer.apply(outgoing);
        request.addHeader(AuthHeaders.INTERNAL_TOKEN, outgoing.getFirst(AuthHeaders.INTERNAL_TOKEN));

        MockFilterChain chain = new MockFilterChain();
        new InternalTokenFilter(TOKEN, InternalTokenFilter.Mode.ENFORCE, EXCLUDED, CLOCK)
                .doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(new InternalTokenSigner(null).sign(ACCOUNT, "MEMBER")).isEmpty();
    }
}
