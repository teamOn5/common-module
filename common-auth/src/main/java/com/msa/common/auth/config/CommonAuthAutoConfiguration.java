package com.msa.common.auth.config;

import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.msa.common.auth.CurrentUserArgumentResolver;
import com.msa.common.auth.RequireRoleInterceptor;
import com.msa.common.auth.internal.InternalToken;
import com.msa.common.auth.internal.InternalTokenFilter;
import com.msa.common.auth.internal.InternalTokenSigner;

/**
 * 설정
 * <pre>
 * common.auth.internal-token.secret         (없으면 환경변수 INTERNAL_TOKEN_SECRET)
 * common.auth.internal-token.mode           OFF | LOG | ENFORCE (기본 LOG)
 * common.auth.internal-token.max-skew       기본 60s
 * common.auth.internal-token.excluded-paths 기본 /actuator/**, /v3/api-docs/**, /swagger-ui/**, /swagger-ui.html, /error
 * </pre>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class CommonAuthAutoConfiguration {

    static final String PREFIX = "common.auth.internal-token.";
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
        List<String> excluded = Arrays.stream(environment.getProperty(PREFIX + "excluded-paths", DEFAULT_EXCLUDED_PATHS).split(","))
                .map(String::trim)
                .filter(path -> !path.isEmpty())
                .toList();
        return new InternalTokenFilter(token, mode, excluded, Clock.systemUTC());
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
