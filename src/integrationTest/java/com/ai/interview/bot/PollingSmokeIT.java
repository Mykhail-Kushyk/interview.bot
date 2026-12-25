package com.ai.interview.bot;

import com.ai.interview.bot.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Other tests hand messages to the bot directly. Here polling is on, as in production, so the bot
 * has to fetch the message from Telegram by itself.
 */
@TestPropertySource(properties = "bot.enabled=true")
@DirtiesContext // shuts this app down afterwards, so it doesn't keep polling during other tests
class PollingSmokeIT extends IntegrationTest {

    @Test
    void botFetchesMessageFromTelegramAndReplies() {
        telegram.hasMessageWaiting("/start");

        // The bot works in the background, so wait for its reply
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(telegram.sentTexts()).singleElement().asString().startsWith("Welcome!"));
    }
}
