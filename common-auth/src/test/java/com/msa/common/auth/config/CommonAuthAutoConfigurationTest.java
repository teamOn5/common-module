package com.msa.common.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.msa.common.auth.AccessRule;
import com.msa.common.auth.AccessRuleFilter;
import com.msa.common.auth.internal.InternalFeignConfig;
import com.msa.common.auth.internal.InternalTokenFeignInterceptor;
import com.msa.common.auth.internal.InternalTokenFilter;
import com.msa.common.core.type.UserRole;
import com.msa.common.auth.internal.InternalTokenSigner;

class CommonAuthAutoConfigurationTest {

    private static final String SECRET = "test-internal-token-secret-at-least-32-bytes!";

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(CommonAuthAutoConfiguration.class));

    @Test
    void 기본은_LOG_모드로_필터와_서명기를_등록한다() {
        runner.withPropertyValues("INTERNAL_TOKEN_SECRET=" + SECRET).run(context -> {
            assertThat(context).hasSingleBean(InternalTokenFilter.class);
            assertThat(context.getBean(InternalTokenSigner.class).sign("a", "MEMBER")).isPresent();
        });
    }

    @Test
    void 비밀_키가_없어도_LOG_모드는_기동하고_서명하지_않는다() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(InternalTokenSigner.class).sign("a", "MEMBER")).isEmpty();
        });
    }

    @Test
    void ENFORCE_인데_비밀_키가_없으면_기동하지_않는다() {
        runner.withPropertyValues("common.auth.internal-token.mode=enforce")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void yaml_접근_규칙을_순서대로_읽는다() {
        runner.withPropertyValues(
                "common.auth.access-rules[0].paths=/internal/**",
                "common.auth.access-rules[0].access=permit-all",
                "common.auth.access-rules[1].paths=/api/v1/seller/**, /api/v1/admin/**",
                "common.auth.access-rules[1].roles=SELLER, MANAGER",
                "common.auth.access-rules[2].paths=/api/v1/products/**",
                "common.auth.access-rules[2].methods=GET",
                "common.auth.access-rules[2].access=permit-all"
        ).run(context -> {
            List<AccessRule> rules = context.getBean(AccessRuleFilter.class).rules();
            assertThat(rules).hasSize(3);
            assertThat(rules.get(0).access()).isEqualTo(AccessRule.Access.PERMIT_ALL);
            assertThat(rules.get(1).paths()).hasSize(2);
            assertThat(rules.get(1).roles()).containsExactlyInAnyOrder(UserRole.SELLER, UserRole.MANAGER);
            assertThat(rules.get(2).methods()).containsExactly("GET");
        });
    }

    @Test
    void 규칙이_없어도_필터는_등록된다() {
        runner.run(context -> assertThat(context.getBean(AccessRuleFilter.class).rules()).isEmpty());
    }

    @Test
    void 규칙을_끄면_읽지_않는다() {
        runner.withPropertyValues(
                "common.auth.access-rules-enabled=false",
                "common.auth.access-rules[0].paths=/api/**",
                "common.auth.access-rules[0].roles=MANAGER"
        ).run(context -> assertThat(context.getBean(AccessRuleFilter.class).rules()).isEmpty());
    }

    @Test
    void 규칙_역할_오타면_기동하지_않는다() {
        runner.withPropertyValues(
                "common.auth.access-rules[0].paths=/api/v1/seller/**",
                "common.auth.access-rules[0].roles=SELER"
        ).run(context -> assertThat(context).hasFailed());
    }

    @Test
    void 비밀_키가_32바이트보다_짧으면_기동하지_않는다() {
        runner.withPropertyValues("common.auth.internal-token.secret=short")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void Feign_이_있으면_전역_서명_인터셉터를_등록한다() {
        runner.run(context -> assertThat(context).hasSingleBean(InternalTokenFeignInterceptor.class)
                .hasBean("internalTokenFeignGlobalInterceptor"));
    }

    @Test
    void Feign_전역_서명은_속성으로_끌_수_있다() {
        runner.withPropertyValues("common.auth.internal-token.feign.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(InternalTokenFeignInterceptor.class));
    }

    @Test
    void Feign_이_없으면_등록하지_않고_기동한다() {
        runner.withClassLoader(new FilteredClassLoader("feign."))
                .run(context -> assertThat(context).hasNotFailed().doesNotHaveBean("internalTokenFeignGlobalInterceptor"));
    }

    @Test
    void InternalFeignConfig_는_지정한_클라이언트_컨텍스트에만_인터셉터를_만든다() {
        runner.withPropertyValues("common.auth.internal-token.feign.enabled=false").run(parent -> {
            try (AnnotationConfigApplicationContext client = new AnnotationConfigApplicationContext()) {
                client.setParent(parent);
                client.register(InternalFeignConfig.class);
                client.refresh();

                assertThat(client.getBean(InternalTokenFeignInterceptor.class)).isNotNull();
                assertThat(parent).doesNotHaveBean(InternalTokenFeignInterceptor.class);
            }
        });
    }
}
