package com.ai.interview.bot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.telegram.telegrambots.meta.ApiConstants;

@Data
@ConfigurationProperties(prefix = "bot")
public class BotProperties {
    private String token;
    private String username;
    /** Telegram API address. Only integration tests override it, to point the bot at a fake server. */
    private String baseUrl = ApiConstants.BASE_URL;
}
