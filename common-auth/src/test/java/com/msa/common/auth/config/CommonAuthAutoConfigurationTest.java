package com.msa.common.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import com.msa.common.auth.internal.InternalTokenFilter;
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
    void 비밀_키가_32바이트보다_짧으면_기동하지_않는다() {
        runner.withPropertyValues("common.auth.internal-token.secret=short")
                .run(context -> assertThat(context).hasFailed());
    }
}
