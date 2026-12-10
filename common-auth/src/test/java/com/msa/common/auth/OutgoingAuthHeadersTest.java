package com.msa.common.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

import com.msa.common.auth.internal.InternalToken;
import com.msa.common.auth.internal.InternalTokenFeignInterceptor;
import com.msa.common.auth.internal.InternalTokenSigner;
import com.msa.common.core.type.UserRole;

import feign.RequestTemplate;
import feign.Target;

/**
 * 서비스 간 호출 헤더: 계정 헤더가 없으면 현재 사용자로 채우고, X-Account-Id · X-User-Role 로 서명한다.
 */
class OutgoingAuthHeadersTest {

    static final String SECRET = "test-internal-token-secret-at-least-32-bytes!";
    static final Instant NOW = Instant.ofEpochSecond(1765152000L);
    static final UUID CURRENT = UUID.fromString("3f9c1e2a-0000-4000-8000-000000000001");

    final InternalToken token = new InternalToken(SECRET, Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofSeconds(60));
    final InternalTokenSigner signer = new InternalTokenSigner(token);
    final InternalTokenFeignInterceptor feign = new InternalTokenFeignInterceptor(signer);

    @AfterEach
    void clear() {
        AuthContextHolder.clear();
    }

    @Test
    void Feign_계정_헤더가_없으면_현재_사용자로_채우고_서명한다() {
        AuthContextHolder.set(new AuthUser(CURRENT, UserRole.SELLER));
        RequestTemplate template = new RequestTemplate();

        feign.apply(template);

        assertThat(template.headers().get(AuthHeaders.ACCOUNT_ID)).containsExactly(CURRENT.toString());
        assertThat(template.headers().get(AuthHeaders.USER_ROLE)).containsExactly("SELLER");
        assertThat(token.verify(single(template, AuthHeaders.INTERNAL_TOKEN), CURRENT.toString(), "SELLER"))
                .isEqualTo(InternalToken.Result.VALID);
    }

    @Test
    void Feign_직접_넣은_계정_헤더는_그대로_두고_그_값으로_서명한다() {
        AuthContextHolder.set(new AuthUser(CURRENT, UserRole.SELLER));
        String other = UUID.randomUUID().toString();
        RequestTemplate template = new RequestTemplate()
                .header(AuthHeaders.ACCOUNT_ID, other)
                .header(AuthHeaders.USER_ROLE, "MANAGER");

        feign.apply(template);

        assertThat(template.headers().get(AuthHeaders.ACCOUNT_ID)).containsExactly(other);
        assertThat(template.headers().get(AuthHeaders.USER_ROLE)).containsExactly("MANAGER");
        assertThat(token.verify(single(template, AuthHeaders.INTERNAL_TOKEN), other, "MANAGER"))
                .isEqualTo(InternalToken.Result.VALID);
    }

    @Test
    void Feign_현재_사용자가_없으면_빈_계정으로_서명하고_이전_토큰은_바꿔_쓴다() {
        RequestTemplate template = new RequestTemplate().header(AuthHeaders.INTERNAL_TOKEN, "v1.0.forged");

        feign.apply(template);

        assertThat(template.headers()).doesNotContainKeys(AuthHeaders.ACCOUNT_ID, AuthHeaders.USER_ROLE);
        assertThat(token.verify(single(template, AuthHeaders.INTERNAL_TOKEN), null, null))
                .isEqualTo(InternalToken.Result.VALID);
    }

    @Test
    void Feign_비밀_키가_없으면_토큰_없이_계정_헤더만_전파한다() {
        AuthContextHolder.set(new AuthUser(CURRENT, UserRole.MEMBER));
        RequestTemplate template = new RequestTemplate();

        new InternalTokenFeignInterceptor(new InternalTokenSigner(null)).apply(template);

        assertThat(template.headers().get(AuthHeaders.ACCOUNT_ID)).containsExactly(CURRENT.toString());
        assertThat(template.headers()).doesNotContainKey(AuthHeaders.INTERNAL_TOKEN);
    }

    @Test
    void RestClient_도_같은_규칙으로_채우고_서명한다() {
        AuthContextHolder.set(new AuthUser(CURRENT, UserRole.MANAGER));
        HttpHeaders headers = new HttpHeaders();

        signer.apply(headers);

        assertThat(headers.getFirst(AuthHeaders.ACCOUNT_ID)).isEqualTo(CURRENT.toString());
        assertThat(headers.getFirst(AuthHeaders.USER_ROLE)).isEqualTo("MANAGER");
        assertThat(token.verify(headers.getFirst(AuthHeaders.INTERNAL_TOKEN), CURRENT.toString(), "MANAGER"))
                .isEqualTo(InternalToken.Result.VALID);
    }

    @Test
    void 전역_Feign_인터셉터는_서비스_이름으로_호출하는_클라이언트에_서명한다() {
        AuthContextHolder.set(new AuthUser(CURRENT, UserRole.SELLER));
        InternalTokenFeignInterceptor global = InternalTokenFeignInterceptor.serviceDiscoveryOnly(signer);

        for (String url : List.of("http://shop-service", "http://SHOP-SERVICE/api/v1", "http://shop-service:8080")) {
            RequestTemplate template = target(new RequestTemplate(), "shop-service", url);
            global.apply(template);

            assertThat(token.verify(single(template, AuthHeaders.INTERNAL_TOKEN), CURRENT.toString(), "SELLER"))
                    .as(url).isEqualTo(InternalToken.Result.VALID);
        }
    }

    @Test
    void 전역_Feign_인터셉터는_url_을_지정한_외부_클라이언트를_건드리지_않는다() {
        AuthContextHolder.set(new AuthUser(CURRENT, UserRole.SELLER));
        InternalTokenFeignInterceptor global = InternalTokenFeignInterceptor.serviceDiscoveryOnly(signer);
        RequestTemplate external = target(new RequestTemplate(), "toss", "https://api.tosspayments.com");
        RequestTemplate unknown = new RequestTemplate();

        global.apply(external);
        global.apply(unknown);

        assertThat(external.headers()).doesNotContainKeys(AuthHeaders.ACCOUNT_ID, AuthHeaders.INTERNAL_TOKEN);
        assertThat(unknown.headers()).doesNotContainKeys(AuthHeaders.ACCOUNT_ID, AuthHeaders.INTERNAL_TOKEN);
    }

    @Test
    void 클라이언트별_Feign_인터셉터는_url_을_지정해도_서명한다() {
        RequestTemplate template = target(new RequestTemplate(), "shop-service", "http://10.0.0.5:8080");

        feign.apply(template);

        assertThat(token.verify(single(template, AuthHeaders.INTERNAL_TOKEN), null, null))
                .isEqualTo(InternalToken.Result.VALID);
    }

    private static RequestTemplate target(RequestTemplate template, String name, String url) {
        template.feignTarget(new Target.HardCodedTarget<>(Object.class, name, url));
        return template;
    }

    private static String single(RequestTemplate template, String name) {
        List<String> values = List.copyOf(template.headers().get(name));
        assertThat(values).hasSize(1);
        return values.get(0);
    }
}
