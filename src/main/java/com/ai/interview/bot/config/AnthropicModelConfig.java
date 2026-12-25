package com.ai.interview.bot.config;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.web.client.ResourceAccessException;

@Configuration
@EnableConfigurationProperties(ClaudeRetryProperties.class)
public class AnthropicModelConfig {

    /**
     * Override the autoconfigured AnthropicChatModel to suppress temperature and disable
     * extended thinking. claude-sonnet-5 has thinking on by default; left enabled, its
     * "thinking" content blocks can consume the whole maxTokens budget before any visible
     * text is produced, and generateQuestion/evaluateAnswer don't need the reasoning trace.
     * By defining this bean here, the autoconfiguration's @ConditionalOnMissingBean skips its own.
     */
    @Bean
    public AnthropicChatModel anthropicChatModel(AnthropicApi anthropicApi, ClaudeRetryProperties retry) {
        return AnthropicChatModel.builder()
                .anthropicApi(anthropicApi)
                .defaultOptions(AnthropicChatOptions.builder()
                        .model("claude-sonnet-5")
                        .maxTokens(2048)
                        .thinking(AnthropicApi.ThinkingType.DISABLED, null)
                        .build())
                .retryTemplate(retryTemplate(retry))
                .build();
    }

    /**
     * Without this, Spring AI makes 10 attempts over about 19 minutes. The bot handles one message
     * at a time, so it would not even answer /start while Claude is down.
     */
    private static RetryTemplate retryTemplate(ClaudeRetryProperties retry) {
        return RetryTemplate.builder()
                .maxAttempts(retry.maxAttempts())
                .fixedBackoff(retry.delay())
                .retryOn(TransientAiException.class) // Claude answered with a server error
                .retryOn(ResourceAccessException.class) // no connection, or no answer in time
                .build();
    }
}
