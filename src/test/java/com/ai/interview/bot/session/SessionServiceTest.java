package com.ai.interview.bot.session;

import com.ai.interview.bot.domain.Level;
import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.Topic;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.repository.UserSessionRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionServiceTest {

    private final UserSessionRepository repository = mock(UserSessionRepository.class);
    private final SessionService service = new SessionService(repository);

    @Test
    void getOrCreateOnNewChatIdCreatesAndSavesAFreshSession() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserSession result = service.getOrCreate(1L);

        assertThat(result.getChatId()).isEqualTo(1L);
        assertThat(result.getState()).isEqualTo(SessionState.IDLE);
        verify(repository).save(any(UserSession.class));
    }

    @Test
    void getOrCreateOnExistingChatIdReturnsItWithoutCreatingADuplicate() {
        UserSession existing = new UserSession(1L);
        existing.setState(SessionState.AWAITING_ANSWER);
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        UserSession result = service.getOrCreate(1L);

        assertThat(result).isSameAs(existing);
        verify(repository, never()).save(any());
    }

    @Test
    void saveDelegatesDirectlyToRepository() {
        UserSession session = new UserSession(1L);

        service.save(session);

        verify(repository).save(session);
    }

    @Test
    void resetNullsTopicLevelQuestionAndSubtopicAndSetsStateIdle() {
        UserSession existing = new UserSession(1L);
        existing.setState(SessionState.AWAITING_ANSWER);
        existing.setTopic(Topic.JAVA);
        existing.setLevel(Level.MIDDLE);
        existing.setCurrentQuestion("What is a HashMap?");
        existing.setCurrentSubtopic("Collections");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        service.reset(1L);

        ArgumentCaptor<UserSession> captor = ArgumentCaptor.forClass(UserSession.class);
        verify(repository, times(1)).save(captor.capture());
        UserSession saved = captor.getValue();
        assertThat(saved.getState()).isEqualTo(SessionState.IDLE);
        assertThat(saved.getTopic()).isNull();
        assertThat(saved.getLevel()).isNull();
        assertThat(saved.getCurrentQuestion()).isNull();
        assertThat(saved.getCurrentSubtopic()).isNull();
    }

    @Test
    void resetWithNoExistingSessionCreatesAFreshIdleOne() {
        when(repository.findById(1L)).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service.reset(1L);

        ArgumentCaptor<UserSession> captor = ArgumentCaptor.forClass(UserSession.class);
        verify(repository, times(2)).save(captor.capture()); // once from getOrCreate, once from reset itself
        UserSession lastSaved = captor.getAllValues().get(1);
        assertThat(lastSaved.getState()).isEqualTo(SessionState.IDLE);
        assertThat(lastSaved.getTopic()).isNull();
    }
}
