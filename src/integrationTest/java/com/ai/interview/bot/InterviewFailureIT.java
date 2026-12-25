package com.ai.interview.bot;

import com.ai.interview.bot.domain.SessionState;
import com.ai.interview.bot.domain.Verdict;
import com.ai.interview.bot.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.assertj.core.api.Assertions.assertThat;

/** What the user experiences when Claude or Telegram misbehaves. */
class InterviewFailureIT extends IntegrationTest {

    private static final String FIRST_QUESTION = "What is a HashMap?";
    private static final String SECOND_QUESTION = "What is a deadlock?";

    @Test
    void userIsAskedToRetryWhenClaudeLeavesOutTheVerdict() {
        claude.willAskQuestions(FIRST_QUESTION, SECOND_QUESTION);
        claude.willEvaluateWithoutVerdict("Looks good");
        userSends("/start");
        userSends("Java");
        userSends("Middle");

        userSends("It stores key-value pairs");

        assertThat(telegram.sentTexts().getLast())
                .isEqualTo("Sorry, failed to evaluate your answer. Please try again.");
        assertThat(answers.findAll()).isEmpty();
        assertThat(sessions.findById(CHAT_ID)).hasValueSatisfying(session -> {
            assertThat(session.getState()).isEqualTo(SessionState.AWAITING_ANSWER);
            assertThat(session.getCurrentQuestion()).isEqualTo(FIRST_QUESTION);
        });

        // Sending the answer again works once Claude behaves
        claude.willEvaluateAs(Verdict.CORRECT, "Looks good");
        userSends("It stores key-value pairs");

        assertThat(answers.findAll()).hasSize(1);
        assertThat(telegram.sentTexts().getLast()).isEqualTo(SECOND_QUESTION);
    }

    @Test
    void userIsAskedToRetryWhenFeedbackIsTooLongForTelegram() {
        claude.willAskQuestions(FIRST_QUESTION);
        claude.willEvaluateAs(Verdict.PARTIAL, "a".repeat(4097));
        userSends("/start");
        userSends("Java");
        userSends("Middle");

        userSends("It stores key-value pairs");

        assertThat(telegram.sentTexts().getLast())
                .isEqualTo("Sorry, failed to evaluate your answer. Please try again.");
        // Nothing saved, so answering again can't record the same answer twice
        assertThat(answers.findAll()).isEmpty();
    }

    @Test
    @Timeout(20)
    void botGivesUpAfterThreeAttemptsWhenClaudeIsDown() {
        claude.isDown();
        userSends("/start");
        userSends("Java");

        userSends("Middle");

        assertThat(claude.questionRequests()).hasSize(3);
        assertThat(telegram.sentTexts().getLast())
                .isEqualTo("Sorry, failed to generate a question. Please try again.");
    }

    @Test
    @Timeout(20)
    void botTriesAgainWhenClaudeDoesNotAnswerInTime() {
        claude.willAskQuestions(FIRST_QUESTION);
        claude.hangsOnce();
        userSends("/start");
        userSends("Java");

        userSends("Middle");

        assertThat(claude.questionRequests()).hasSize(2);
        assertThat(telegram.sentTexts().getLast()).isEqualTo(FIRST_QUESTION);
    }
}
