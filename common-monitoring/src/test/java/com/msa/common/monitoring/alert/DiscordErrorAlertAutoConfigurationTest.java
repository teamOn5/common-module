package com.msa.common.monitoring.alert;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.annotation.ImportCandidates;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;

import com.msa.common.core.error.ServerErrorNotifier;

class DiscordErrorAlertAutoConfigurationTest {

    private final WebApplicationContextRunner webContextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(DiscordErrorAlertAutoConfiguration.class));

    @Test
    void 웹훅_URL_이_있으면_알림_빈을_등록한다() {
        webContextRunner.withPropertyValues("common.monitoring.discord.webhook-url=http://127.0.0.1:1/hook")
                .run(context -> assertThat(context).hasSingleBean(ServerErrorNotifier.class));
    }

    @Test
    void 웹훅_URL_이_비어_있으면_등록하지_않는다() {
        webContextRunner.withPropertyValues("common.monitoring.discord.webhook-url=")
                .run(context -> assertThat(context).doesNotHaveBean(ServerErrorNotifier.class));
    }

    @Test
    void 웹훅_URL_설정이_없으면_등록하지_않는다() {
        webContextRunner.run(context -> assertThat(context).doesNotHaveBean(ServerErrorNotifier.class));
    }

    @Test
    void AutoConfiguration_imports_에_등록되어_있다() {
        assertThat(ImportCandidates.load(AutoConfiguration.class, getClass().getClassLoader()))
                .contains(DiscordErrorAlertAutoConfiguration.class.getName());
    }
}
