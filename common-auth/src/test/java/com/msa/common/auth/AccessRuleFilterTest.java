package com.msa.common.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.msa.common.core.error.BusinessException;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

class AccessRuleFilterTest {

    private static final Clock CLOCK = Clock.fixed(Instant.ofEpochSecond(1765152000L), ZoneOffset.UTC);
    private static final String ACCOUNT = "3f9c1e2a-0000-4000-8000-000000000001";
    private static final List<String> EXCLUDED = List.of("/actuator/**", "/v3/api-docs/**", "/swagger-ui/**", "/error");

    private static final List<AccessRule> RULES = List.of(
            rule(List.of("/internal/**"), null, null, "permit-all"),
            rule(List.of("/api/v1/seller/**"), null, List.of("SELLER", "MANAGER"), null),
            rule(List.of("/api/v1/products/**"), List.of("GET"), null, "permit-all"),
            rule(List.of("/api/v1/**"), null, null, "authenticated")
    );

    private final AccessRuleFilter filter = new AccessRuleFilter(RULES, EXCLUDED, CLOCK);

    @AfterEach
    void clear() {
        AuthContextHolder.clear();
    }

    private static AccessRule rule(List<String> paths, List<String> methods, List<String> roles, String access) {
        return AccessRule.from(0, new AccessRule.Definition(paths, methods, roles, access));
    }

    private static MockHttpServletRequest request(String method, String uri, String role) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        if (role != null) {
            request.addHeader(AuthHeaders.ACCOUNT_ID, ACCOUNT);
            request.addHeader(AuthHeaders.USER_ROLE, role);
        }
        return request;
    }

    private Result run(MockHttpServletRequest request) throws Exception {
        AtomicReference<AuthUser> seen = new AtomicReference<>();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse res) {
                seen.set(AuthContextHolder.current().orElse(null));
            }
        });
        filter.doFilter(request, response, chain);
        return new Result(response, chain.getRequest() != null, seen.get());
    }

    private record Result(MockHttpServletResponse response, boolean passed, AuthUser user) {
    }

    @Test
    void 역할이_맞으면_통과하고_컨텍스트에_사용자가_있다() throws Exception {
        Result result = run(request("POST", "/api/v1/seller/shops/1/lives", "SELLER"));

        assertThat(result.passed()).isTrue();
        assertThat(result.user().accountId().toString()).isEqualTo(ACCOUNT);
        assertThat(result.user().role().name()).isEqualTo("SELLER");
    }

    @Test
    void 역할이_다르면_403() throws Exception {
        Result result = run(request("POST", "/api/v1/seller/shops/1/lives", "MEMBER"));

        assertThat(result.passed()).isFalse();
        assertThat(result.response().getStatus()).isEqualTo(403);
        assertThat(result.response().getContentAsString()).contains("\"code\":\"COMMON4030\"");
    }

    @Test
    void 로그인이_필요한데_헤더가_없으면_401() throws Exception {
        Result result = run(request("GET", "/api/v1/orders", null));

        assertThat(result.passed()).isFalse();
        assertThat(result.response().getStatus()).isEqualTo(401);
        assertThat(result.response().getContentAsString()).contains("\"code\":\"COMMON4010\"");
    }

    @Test
    void 계정_헤더가_UUID_가_아니면_비로그인으로_본다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/orders");
        request.addHeader(AuthHeaders.ACCOUNT_ID, "not-a-uuid");

        assertThat(run(request).response().getStatus()).isEqualTo(401);
    }

    @Test
    void 처음_맞는_규칙만_적용한다() throws Exception {
        assertThat(run(request("GET", "/api/v1/products/10", null)).passed()).isTrue();
        assertThat(run(request("POST", "/api/v1/products/10", null)).response().getStatus()).isEqualTo(401);
    }

    @Test
    void permit_all_경로는_헤더_없이_통과한다() throws Exception {
        Result result = run(request("POST", "/internal/shops/1/members", null));

        assertThat(result.passed()).isTrue();
        assertThat(result.user()).isNull();
    }

    @Test
    void 맞는_규칙이_없으면_통과한다() throws Exception {
        assertThat(run(request("GET", "/health-check", null)).passed()).isTrue();
    }

    @Test
    void OPTIONS_와_제외_경로는_검사하지_않는다() throws Exception {
        assertThat(run(request("OPTIONS", "/api/v1/seller/shops", null)).passed()).isTrue();
        assertThat(run(request("GET", "/actuator/health", null)).passed()).isTrue();
        assertThat(run(request("GET", "/swagger-ui/index.html", null)).passed()).isTrue();
    }

    @Test
    void 인코딩_매트릭스_파라미터_끝_슬래시로_우회할_수_없다() throws Exception {
        assertThat(run(request("GET", "/api/v1/%73eller/shops", "MEMBER")).response().getStatus()).isEqualTo(403);
        assertThat(run(request("GET", "/api/v1/seller;x=1/shops", "MEMBER")).response().getStatus()).isEqualTo(403);
        assertThat(run(request("GET", "/api/v1/seller/", "MEMBER")).response().getStatus()).isEqualTo(403);
        assertThat(run(request("GET", "/api/v1/seller", "MEMBER")).response().getStatus()).isEqualTo(403);
    }

    @Test
    void 컨텍스트_경로를_빼고_매칭한다() throws Exception {
        MockHttpServletRequest request = request("GET", "/app/api/v1/seller/shops", "MEMBER");
        request.setContextPath("/app");

        assertThat(run(request).response().getStatus()).isEqualTo(403);
    }

    @Test
    void 요청이_끝나면_컨텍스트를_비운다() throws Exception {
        run(request("GET", "/api/v1/orders", "MEMBER"));

        assertThat(AuthContextHolder.current()).isEmpty();
        assertThatThrownBy(AuthContextHolder::require).isInstanceOf(BusinessException.class);
    }

    @Test
    void 규칙이_없으면_막지_않고_컨텍스트만_채운다() throws Exception {
        AccessRuleFilter noRules = new AccessRuleFilter(List.of(), EXCLUDED, CLOCK);
        AtomicReference<AuthUser> seen = new AtomicReference<>();
        MockFilterChain chain = new MockFilterChain(new HttpServlet() {
            @Override
            protected void service(HttpServletRequest req, HttpServletResponse res) {
                seen.set(AuthContextHolder.require());
            }
        });

        noRules.doFilter(request("GET", "/api/v1/seller/shops", "MEMBER"), new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(seen.get().role().name()).isEqualTo("MEMBER");
        assertThat(AuthContextHolder.currentAccountId()).isEmpty();
    }
}
