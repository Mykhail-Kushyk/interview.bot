package com.ai.interview.bot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "claude.retry")
public record ClaudeRetryProperties(int maxAttempts, Duration delay) {
}
