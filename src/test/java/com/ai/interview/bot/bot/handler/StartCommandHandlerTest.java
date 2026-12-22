package com.ai.interview.bot.bot.handler;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StartCommandHandlerTest {

    private final SessionService sessionService = mock(SessionService.class);
    private final AbsSender bot = mock(AbsSender.class);
    private final StartCommandHandler handler = new StartCommandHandler(sessionService);

    @Test
    void commandIsSlashStart() {
        assertThat(handler.command()).isEqualTo("/start");
    }

    @Test
    void handleResetsSessionAndSendsWelcomeMessage() throws TelegramApiException {
        Update update = TelegramFixtures.updateWithText(1L, "/start");

        handler.handle(update, bot);

        verify(sessionService).reset(1L);
        verify(bot).execute(any(SendMessage.class));
    }

    @Test
    void handleWrapsTelegramSendFailureAsRuntimeException() throws TelegramApiException {
        when(bot.execute(any(SendMessage.class))).thenThrow(new TelegramApiException("boom"));
        Update update = TelegramFixtures.updateWithText(1L, "/start");

        assertThatThrownBy(() -> handler.handle(update, bot)).isInstanceOf(RuntimeException.class);
    }
}
