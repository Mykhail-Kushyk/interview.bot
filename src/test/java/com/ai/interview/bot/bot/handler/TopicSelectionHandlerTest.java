package com.ai.interview.bot.bot.handler;

import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.session.SessionService;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TopicSelectionHandlerTest {

    private final SessionService sessionService = mock(SessionService.class);
    private final AbsSender bot = mock(AbsSender.class);
    private final TopicSelectionHandler handler = new TopicSelectionHandler(sessionService);

    @Test
    void stateIsIdle() {
        assertThat(handler.state()).isEqualTo(SessionState.IDLE);
    }

    @Test
    void handleOnValidTopicAdvancesStateAndPromptsForLevel() throws TelegramApiException {
        UserSession session = new UserSession(1L);
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        Update update = TelegramFixtures.updateWithText(1L, "Java");

        handler.handle(update, bot);

        assertThat(session.getTopic()).isEqualTo(Topic.JAVA);
        assertThat(session.getState()).isEqualTo(SessionState.AWAITING_LEVEL);
        verify(sessionService).save(session);
        verify(bot).execute(any(SendMessage.class));
    }

    @Test
    void handleAcceptsTopicInputRegardlessOfCaseOrWhitespace() {
        UserSession session = new UserSession(1L);
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        Update update = TelegramFixtures.updateWithText(1L, "  sql  ");

        handler.handle(update, bot);

        assertThat(session.getTopic()).isEqualTo(Topic.SQL);
    }

    @Test
    void handleOnInvalidTopicRePromptsAndLeavesSessionUntouched() {
        Update update = TelegramFixtures.updateWithText(1L, "Python");

        handler.handle(update, bot);

        verify(sessionService, never()).save(any());
    }

    @Test
    void handleWrapsTelegramSendFailureAsRuntimeException() throws TelegramApiException {
        when(bot.execute(any(SendMessage.class))).thenThrow(new TelegramApiException("boom"));
        Update update = TelegramFixtures.updateWithText(1L, "Python");

        assertThatThrownBy(() -> handler.handle(update, bot)).isInstanceOf(RuntimeException.class);
    }
}
