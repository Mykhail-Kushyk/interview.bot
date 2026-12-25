package com.ai.interview.bot.support;

import com.ai.interview.bot.bot.InterviewBot;
import com.ai.interview.bot.repository.AnswerRecordRepository;
import com.ai.interview.bot.repository.UserSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base for tests that run the whole bot: real Spring app and real Postgres, with fake Telegram
 * and fake Claude servers. The app, database and servers start once and are shared by all tests;
 * their contents are wiped before each test.
 */
@SpringBootTest
@ActiveProfiles("it")
@Import(IntegrationTest.PostgresConfig.class)
public abstract class IntegrationTest {

    protected static final long CHAT_ID = 1L;

    protected static final FakeTelegram telegram = new FakeTelegram();
    protected static final FakeClaude claude = new FakeClaude();

    static {
        telegram.start();
        claude.start();
    }

    @Autowired
    protected UserSessionRepository sessions;

    @Autowired
    protected AnswerRecordRepository answers;

    @Autowired
    private InterviewBot bot;

    /** Points the app at the fake servers, whose ports are only known once they have started. */
    @DynamicPropertySource
    static void fakeServerUrls(DynamicPropertyRegistry registry) {
        registry.add("bot.base-url", telegram::baseUrl);
        registry.add("spring.ai.anthropic.base-url", claude::baseUrl);
    }

    @BeforeEach
    void startClean() {
        answers.deleteAll();
        sessions.deleteAll();
        telegram.reset();
        claude.reset();
    }

    /** Delivers a message to the bot as if the user typed it; returns once the bot has finished. */
    protected void userSends(String text) {
        Chat chat = new Chat();
        chat.setId(CHAT_ID);
        Message message = new Message();
        message.setChat(chat);
        message.setText(text);
        Update update = new Update();
        update.setMessage(message);

        bot.onUpdateReceived(update);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresConfig {

        /** Same major version as docker-compose.yml. @ServiceConnection sets the datasource URL. */
        @Bean
        @ServiceConnection
        PostgreSQLContainer<?> postgres() {
            return new PostgreSQLContainer<>("postgres:16");
        }
    }
}
