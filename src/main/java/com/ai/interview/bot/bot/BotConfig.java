package com.ai.interview.bot.bot;

import com.ai.interview.bot.config.BotProperties;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Configuration
@EnableConfigurationProperties(BotProperties.class)
public class BotConfig {

    @Bean
    @ConditionalOnProperty(name = "bot.enabled", havingValue = "true", matchIfMissing = true)
    public ApplicationRunner botRegistrar(InterviewBot bot) {
        return args -> new TelegramBotsApi(DefaultBotSession.class).registerBot(bot);
    }
}
