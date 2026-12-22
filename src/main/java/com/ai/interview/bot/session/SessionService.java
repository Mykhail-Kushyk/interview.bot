package com.ai.interview.bot.session;

import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.UserSession;
import com.ai.interview.bot.repository.UserSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionService {

    private final UserSessionRepository repository;

    public SessionService(UserSessionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public UserSession getOrCreate(long chatId) {
        return repository.findById(chatId)
                .orElseGet(() -> repository.save(new UserSession(chatId)));
    }

    @Transactional
    public void save(UserSession session) {
        repository.save(session);
    }

    @Transactional
    public void reset(long chatId) {
        UserSession session = getOrCreate(chatId);
        session.setState(SessionState.IDLE);
        session.setTopic(null);
        session.setLevel(null);
        session.setCurrentQuestion(null);
        session.setCurrentSubtopic(null);
        repository.save(session);
    }
}
