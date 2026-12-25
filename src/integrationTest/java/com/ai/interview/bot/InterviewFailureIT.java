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
    void feedbackArrivesAsPlainTextWhenTelegramRejectsItsHtml() {
        String brokenHtml = "<b>Correct</b>\n- List<String> is a generic type";
        claude.willAskQuestions(FIRST_QUESTION, SECOND_QUESTION);
        claude.willEvaluateAs(Verdict.CORRECT, brokenHtml);
        telegram.rejectsHtml();
        userSends("/start");
        userSends("Java");
        userSends("Middle");

        userSends("It stores key-value pairs");

        assertThat(telegram.sentTexts())
                .endsWith(brokenHtml, "Generating next question...", SECOND_QUESTION);
        assertThat(answers.findAll()).hasSize(1);
    }

    @Test
    void answerIsKeptWhenTheNextQuestionFails() {
        claude.willAskQuestions(FIRST_QUESTION); // no second one, so the next request gets an error
        claude.willEvaluateAs(Verdict.CORRECT, "Looks good");
        userSends("/start");
        userSends("Java");
        userSends("Middle");

        userSends("It stores key-value pairs");

        assertThat(telegram.sentTexts()).contains("Looks good");
        assertThat(telegram.sentTexts().getLast()).startsWith("Sorry, failed to generate next question.");
        assertThat(answers.findAll()).hasSize(1);

        // The message tells the user to send a topic name, so that must work
        userSends("SQL");
        assertThat(telegram.sentTexts().getLast()).startsWith("Choose your level:");
    }

    /**
     * If Claude thinks first, Spring AI takes the thinking for the answer and parsing fails.
     * So every request has to turn thinking off, because claude-sonnet-5 has it on by default.
     */
    @Test
    void everyRequestToClaudeTurnsThinkingOff() {
        claude.willAskQuestions(FIRST_QUESTION, SECOND_QUESTION);
        claude.willEvaluateAs(Verdict.CORRECT, "Looks good");
        userSends("/start");
        userSends("Java");
        userSends("Middle");
        userSends("It stores key-value pairs");

        String thinkingOff = "\"thinking\":{\"type\":\"disabled\"}";
        assertThat(claude.questionRequests()).hasSize(2).allSatisfy(r -> assertThat(r).contains(thinkingOff));
        assertThat(claude.evaluationRequests()).hasSize(1).allSatisfy(r -> assertThat(r).contains(thinkingOff));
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
