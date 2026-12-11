package com.msa.common.monitoring.alert;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

import com.msa.common.core.error.ServerErrorNotifier;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnExpression("'${common.monitoring.discord.webhook-url:}' != ''")
public class DiscordErrorAlertAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ServerErrorNotifier.class)
    public DiscordErrorNotifier discordErrorNotifier(
            @Value("${common.monitoring.discord.webhook-url}") String webhookUrl,
            @Value("${spring.application.name:unknown}") String serviceName,
            Environment environment) {
        String[] profiles = environment.getActiveProfiles();
        String profile = profiles.length == 0 ? "default" : String.join(",", profiles);
        return new DiscordErrorNotifier(webhookUrl, serviceName, profile);
    }
}
