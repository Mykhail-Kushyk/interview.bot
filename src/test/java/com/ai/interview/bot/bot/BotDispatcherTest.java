package com.ai.interview.bot.bot;

import com.ai.interview.bot.bot.handler.CommandHandler;
import com.ai.interview.bot.bot.handler.StateHandler;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.session.SessionService;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BotDispatcherTest {

    private final SessionService sessionService = mock(SessionService.class);
    private final AbsSender bot = mock(AbsSender.class);

    private final CommandHandler startHandler = namedCommandHandler("/start");
    private final CommandHandler statsHandler = namedCommandHandler("/stats");

    private final StateHandler idleHandler = namedStateHandler(SessionState.IDLE);
    private final StateHandler awaitingLevelHandler = namedStateHandler(SessionState.AWAITING_LEVEL);
    private final StateHandler awaitingAnswerHandler = namedStateHandler(SessionState.AWAITING_ANSWER);

    private final BotDispatcher dispatcher = new BotDispatcher(
            List.of(startHandler, statsHandler),
            List.of(idleHandler, awaitingLevelHandler, awaitingAnswerHandler),
            sessionService);

    @Test
    void dispatchDoesNothingWhenUpdateHasNoMessage() {
        Update update = new Update(); // no message set

        dispatcher.dispatch(update, bot);

        verifyNoInteractions(sessionService);
        verify(startHandler, never()).handle(any(), any());
        verify(statsHandler, never()).handle(any(), any());
        verify(idleHandler, never()).handle(any(), any());
    }

    @Test
    void dispatchDoesNothingWhenMessageHasNoText() {
        Update update = updateWithText(1L, null);

        dispatcher.dispatch(update, bot);

        verifyNoInteractions(sessionService);
        verify(startHandler, never()).handle(any(), any());
        verify(statsHandler, never()).handle(any(), any());
        verify(idleHandler, never()).handle(any(), any());
    }

    @Test
    void dispatchRoutesSlashCommandToItsHandler() {
        Update update = updateWithText(1L, "/start");

        dispatcher.dispatch(update, bot);

        verify(startHandler).handle(update, bot);
        verify(statsHandler, never()).handle(any(), any());
        verify(idleHandler, never()).handle(any(), any());
    }

    @Test
    void dispatchStripsBotUsernameSuffixAndArgsFromCommand() {
        Update update = updateWithText(1L, "/start@SomeBot ignored args");

        dispatcher.dispatch(update, bot);

        verify(startHandler).handle(update, bot);
    }

    @Test
    void dispatchIgnoresUnknownCommandsWithoutThrowing() {
        Update update = updateWithText(1L, "/doesNotExist");

        dispatcher.dispatch(update, bot);

        verify(startHandler, never()).handle(any(), any());
        verify(statsHandler, never()).handle(any(), any());
        verify(idleHandler, never()).handle(any(), any());
        verify(awaitingLevelHandler, never()).handle(any(), any());
        verify(awaitingAnswerHandler, never()).handle(any(), any());
    }

    @Test
    void dispatchTrimsLeadingWhitespaceBeforeDetectingACommand() {
        Update update = updateWithText(1L, "   /start");

        dispatcher.dispatch(update, bot);

        verify(startHandler).handle(update, bot);
    }

    @Test
    void dispatchRoutesPlainTextByCurrentSessionStateIdle() {
        UserSession session = new UserSession(1L);
        session.setState(SessionState.IDLE);
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        Update update = updateWithText(1L, "Java");

        dispatcher.dispatch(update, bot);

        verify(idleHandler).handle(update, bot);
        verify(awaitingLevelHandler, never()).handle(any(), any());
        verify(awaitingAnswerHandler, never()).handle(any(), any());
    }

    @Test
    void dispatchRoutesPlainTextByCurrentSessionStateAwaitingLevel() {
        UserSession session = new UserSession(1L);
        session.setState(SessionState.AWAITING_LEVEL);
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        Update update = updateWithText(1L, "Middle");

        dispatcher.dispatch(update, bot);

        verify(awaitingLevelHandler).handle(update, bot);
        verify(idleHandler, never()).handle(any(), any());
        verify(awaitingAnswerHandler, never()).handle(any(), any());
    }

    @Test
    void dispatchRoutesPlainTextByCurrentSessionStateAwaitingAnswer() {
        UserSession session = new UserSession(1L);
        session.setState(SessionState.AWAITING_ANSWER);
        when(sessionService.getOrCreate(1L)).thenReturn(session);
        Update update = updateWithText(1L, "My answer");

        dispatcher.dispatch(update, bot);

        verify(awaitingAnswerHandler).handle(update, bot);
        verify(idleHandler, never()).handle(any(), any());
        verify(awaitingLevelHandler, never()).handle(any(), any());
    }

    private static CommandHandler namedCommandHandler(String command) {
        CommandHandler handler = mock(CommandHandler.class);
        when(handler.command()).thenReturn(command);
        return handler;
    }

    private static StateHandler namedStateHandler(SessionState state) {
        StateHandler handler = mock(StateHandler.class);
        when(handler.state()).thenReturn(state);
        return handler;
    }

    private static Update updateWithText(long chatId, String text) {
        Chat chat = new Chat();
        chat.setId(chatId);
        Message message = new Message();
        message.setChat(chat);
        message.setText(text);
        Update update = new Update();
        update.setMessage(message);
        return update;
    }
}
