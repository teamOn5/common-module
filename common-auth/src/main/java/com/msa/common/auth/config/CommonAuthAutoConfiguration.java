package com.msa.common.auth.config;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.msa.common.auth.AccessRule;
import com.msa.common.auth.AccessRuleFilter;
import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.auth.RequireRoleInterceptor;
import com.msa.common.auth.internal.InternalToken;
import com.msa.common.auth.internal.InternalTokenFeignInterceptor;
import com.msa.common.auth.internal.InternalTokenFilter;
import com.msa.common.auth.internal.InternalTokenSigner;

/**
 * 설정
 * <pre>
 * common.auth.internal-token.secret         (없으면 환경변수 INTERNAL_TOKEN_SECRET)
 * common.auth.internal-token.mode           OFF | LOG | ENFORCE (기본 LOG)
 * common.auth.internal-token.max-skew       기본 60s
 * common.auth.internal-token.excluded-paths 기본 /actuator/**, /v3/api-docs/**, /swagger-ui/**, /swagger-ui.html, /error
 * common.auth.access-rules                  경로별 접근 규칙 목록 (paths, methods, roles 또는 access)
 * common.auth.access-rules-enabled          기본 true
 * common.auth.access-rules-excluded-paths   기본값은 internal-token.excluded-paths 와 같음
 * common.auth.internal-token.feign.enabled  기본 true. Feign 이 있으면 서비스 디스커버리 대상 클라이언트에 서명
 * </pre>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class CommonAuthAutoConfiguration {

    static final String PREFIX = "common.auth.internal-token.";
    static final String ACCESS_RULES = "common.auth.access-rules";
    static final String DEFAULT_EXCLUDED_PATHS = "/actuator/**,/v3/api-docs/**,/swagger-ui/**,/swagger-ui.html,/error";
    private static final Logger log = LoggerFactory.getLogger(CommonAuthAutoConfiguration.class);

    @Bean
    @ConditionalOnMissingBean
    public InternalTokenSigner internalTokenSigner(Environment environment) {
        return new InternalTokenSigner(internalToken(environment));
    }

    @Bean
    @ConditionalOnMissingBean
    public InternalTokenFilter internalTokenFilter(Environment environment) {
        InternalTokenFilter.Mode mode = InternalTokenFilter.Mode.valueOf(
                environment.getProperty(PREFIX + "mode", "LOG").trim().toUpperCase(Locale.ROOT));
        InternalToken token = internalToken(environment);
        if (token == null && mode == InternalTokenFilter.Mode.ENFORCE) {
            throw new IllegalStateException("common.auth.internal-token.mode=ENFORCE 인데 비밀 키가 없습니다");
        }
        if (token == null && mode == InternalTokenFilter.Mode.LOG) {
            log.warn("내부 토큰 비밀 키가 없어 X-Internal-Token 검증을 하지 않습니다");
        }
        List<String> excluded = split(environment.getProperty(PREFIX + "excluded-paths", DEFAULT_EXCLUDED_PATHS));
        return new InternalTokenFilter(token, mode, excluded, Clock.systemUTC());
    }

    @Bean
    @ConditionalOnMissingBean
    public AccessRuleFilter accessRuleFilter(Environment environment) {
        List<AccessRule> rules = accessRules(environment);
        if (!rules.isEmpty()) {
            log.info("common-auth 접근 규칙 {}개 (위에서부터 처음 맞는 규칙 적용)", rules.size());
            for (int i = 0; i < rules.size(); i++) {
                log.info("  [{}] {}", i, rules.get(i));
            }
            String mode = environment.getProperty(PREFIX + "mode", "LOG").trim().toUpperCase(Locale.ROOT);
            if (!"ENFORCE".equals(mode)) {
                log.warn("내부 토큰 모드가 {} 라서 헤더 위조를 막지 못합니다. 접근 규칙은 ENFORCE 에서만 신뢰할 수 있습니다", mode);
            }
        }
        List<String> excluded = split(environment.getProperty(ACCESS_RULES + "-excluded-paths", DEFAULT_EXCLUDED_PATHS));
        return new AccessRuleFilter(rules, excluded, Clock.systemUTC());
    }

    @Bean
    public WebMvcConfigurer commonAuthWebMvcConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(new CurrentUserArgumentResolver());
            }

            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(new RequireRoleInterceptor());
            }
        };
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "feign.RequestInterceptor")
    @ConditionalOnProperty(prefix = "common.auth.internal-token.feign", name = "enabled", havingValue = "true",
            matchIfMissing = true)
    static class FeignSigningConfiguration {

        @Bean
        @ConditionalOnMissingBean(name = "internalTokenFeignGlobalInterceptor")
        InternalTokenFeignInterceptor internalTokenFeignGlobalInterceptor(InternalTokenSigner signer) {
            return InternalTokenFeignInterceptor.serviceDiscoveryOnly(signer);
        }
    }

    static List<AccessRule> accessRules(Environment environment) {
        if (!environment.getProperty(ACCESS_RULES + "-enabled", Boolean.class, true)) {
            return List.of();
        }
        List<AccessRule.Definition> definitions = Binder.get(environment)
                .bind(ACCESS_RULES, Bindable.listOf(AccessRule.Definition.class))
                .orElse(List.of());
        List<AccessRule> rules = new ArrayList<>();
        for (int i = 0; i < definitions.size(); i++) {
            rules.add(AccessRule.from(i, definitions.get(i)));
        }
        return rules;
    }

    private static List<String> split(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(path -> !path.isEmpty())
                .toList();
    }

    static InternalToken internalToken(Environment environment) {
        String secret = environment.getProperty(PREFIX + "secret", "");
        if (secret.isBlank()) {
            secret = environment.getProperty("INTERNAL_TOKEN_SECRET", "");
        }
        if (secret.isBlank()) {
            return null;
        }
        Duration maxSkew = environment.getProperty(PREFIX + "max-skew", Duration.class, Duration.ofSeconds(60));
        return new InternalToken(secret.trim(), Clock.systemUTC(), maxSkew);
    }
}
