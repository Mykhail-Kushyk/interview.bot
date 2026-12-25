package com.ai.interview.bot.bot;

import com.ai.interview.bot.config.BotProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.BotSession;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Configuration
@EnableConfigurationProperties(BotProperties.class)
public class BotConfig {

    /** Starts asking Telegram for new messages. Spring calls stop() when the app shuts down. */
    @Bean(destroyMethod = "stop")
    @ConditionalOnProperty(name = "bot.enabled", havingValue = "true", matchIfMissing = true)
    public BotSession botSession(InterviewBot bot) throws TelegramApiException {
        return new TelegramBotsApi(DefaultBotSession.class).registerBot(bot);
    }
}
